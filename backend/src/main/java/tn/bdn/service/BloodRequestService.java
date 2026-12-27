package tn.bdn.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.bdn.dto.request.CreateBloodRequest;
import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.HospitalStatsResponse;
import tn.bdn.dto.response.PledgeResponse;
import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.RequestStatus;
import tn.bdn.exception.ResourceNotFoundException;
import tn.bdn.repository.BloodRequestRepository;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;

@Service
public class BloodRequestService {
    private final BloodRequestRepository requestRepository;
    private final HospitalProfileRepository hospitalRepository;
    private final DonorProfileRepository donorRepository;
    private final DonationPledgeRepository pledgeRepository;
    private final AlertNotificationService notificationService;

    public BloodRequestService(BloodRequestRepository requestRepository,
                               HospitalProfileRepository hospitalRepository,
                               DonorProfileRepository donorRepository,
                               DonationPledgeRepository pledgeRepository,
                               AlertNotificationService notificationService) {
        this.requestRepository = requestRepository;
        this.hospitalRepository = hospitalRepository;
        this.donorRepository = donorRepository;
        this.pledgeRepository = pledgeRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "activeRequests", key = "'all'")
    public List<BloodRequestResponse> listActive() {
        return requestRepository.findByStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        RequestStatus.ACTIVE, Instant.now()).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BloodRequestResponse getActive(Long id) {
        BloodRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        if (request.getStatus() != RequestStatus.ACTIVE || !request.getExpiresAt().isAfter(Instant.now())) {
            throw new ResourceNotFoundException("Active blood request not found");
        }
        return toResponse(request);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "activeRequests", key = "'matching:' + #email")
    public List<BloodRequestResponse> matchingForDonor(String email) {
        DonorProfile donor = donorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        Instant now = Instant.now();
        Map<Long, PledgeStatus> pledgeStatuses = pledgeRepository.findByDonorIdAndStatusIn(
                donor.getId(), List.of(PledgeStatus.COMMITTED, PledgeStatus.FULFILLED)).stream()
            .collect(Collectors.toMap(pledge -> pledge.getRequest().getId(), DonationPledge::getStatus));
        return Stream.concat(
                requestRepository.findByStatusAndGovernorateAndExpiresAtAfterOrderByCreatedAtDesc(
                    RequestStatus.ACTIVE, donor.getGovernorate(), now).stream(),
                requestRepository.findByStatusAndGovernorateAndExpiresAtBeforeOrderByCreatedAtDesc(
                    RequestStatus.EXPIRED, donor.getGovernorate(), now).stream())
                .filter(request -> donor.getBloodType().canDonateTo(request.getBloodType()))
            .map(request -> {
                PledgeStatus pledgeStatus = pledgeStatuses.get(request.getId());
                return toResponse(request, pledgeStatus != null, pledgeStatus);
            }).toList();
    }

    @Scheduled(fixedDelayString = "${app.requests.expiration-check-interval-ms:60000}")
    @Transactional
    @CacheEvict(value = "activeRequests", allEntries = true)
    public void expireRequests() {
        List<BloodRequest> expiredRequests = requestRepository
                .findByStatusAndExpiresAtBeforeOrderByCreatedAtDesc(RequestStatus.ACTIVE, Instant.now());
        expiredRequests.forEach(request -> request.setStatus(RequestStatus.EXPIRED));
        if (!expiredRequests.isEmpty()) {
            requestRepository.saveAll(expiredRequests);
        }
    }

    @Transactional(readOnly = true)
    public List<BloodRequestResponse> listForHospital(String email) {
        return requestRepository.findByHospitalUserEmailOrderByCreatedAtDesc(email).stream()
                .map(this::toResponse).toList();
    }

        @Transactional(readOnly = true)
        public HospitalStatsResponse statsForHospital(String email) {
        return new HospitalStatsResponse(
            requestRepository.countByHospitalUserEmailAndStatus(email, RequestStatus.ACTIVE),
            requestRepository.countByHospitalUserEmailAndStatusAndUrgencyIn(email, RequestStatus.ACTIVE,
                List.of(tn.bdn.entity.UrgencyLevel.URGENT, tn.bdn.entity.UrgencyLevel.CRITICAL)),
            pledgeRepository.countByHospitalEmailAndStatus(email, PledgeStatus.COMMITTED),
            pledgeRepository.countByHospitalEmailAndStatus(email, PledgeStatus.FULFILLED));
        }

    @Transactional
    @CacheEvict(value = "activeRequests", allEntries = true)
    public BloodRequestResponse create(String email, CreateBloodRequest input) {
        HospitalProfile hospital = hospitalRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital profile not found"));
        BloodRequest saved = requestRepository.save(new BloodRequest(hospital, input.bloodType(),
                input.governorate(), input.city(), input.quantityBags(), input.urgency(),
                input.contactPhone(), input.expiresAt()));
        BloodRequestResponse response = toResponse(saved);
        notificationService.notifyMatchingDonors(saved, response);
        return response;
    }

    @Transactional
    @CacheEvict(value = "activeRequests", allEntries = true)
    public BloodRequestResponse changeStatus(String email, Long requestId, RequestStatus status) {
        if (status != RequestStatus.FULFILLED && status != RequestStatus.CANCELLED) {
            throw new IllegalArgumentException("Hospital requests may only be marked FULFILLED or CANCELLED");
        }
        BloodRequest request = requestRepository.findByIdAndHospitalUserEmail(requestId, email)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        if (request.getStatus() != RequestStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active requests can be closed");
        }
        request.setStatus(status);
        return toResponse(request);
    }

    @Transactional
    @CacheEvict(value = {"activeRequests", "availableDonors"}, allEntries = true, beforeInvocation = false)
    public PledgeResponse pledge(String email, Long requestId) {
        DonorProfile donor = donorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        BloodRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        if (request.getStatus() != RequestStatus.ACTIVE || !request.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("This blood request is no longer active");
        }
        LocalDate nextEligibleDate = donor.getNextEligibleDate();
        if (nextEligibleDate != null && nextEligibleDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous pourrez donner à nouveau à partir du "
                    + nextEligibleDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ".");
        }
        if (!donor.isAvailable()) {
            throw new IllegalArgumentException("Set your availability to available before committing");
        }
        if (donor.getGovernorate() != request.getGovernorate()
                || !donor.getBloodType().canDonateTo(request.getBloodType())) {
            throw new IllegalArgumentException("This request does not match your blood type and governorate");
        }

        var existingPledge = pledgeRepository.findByRequestIdAndDonorId(requestId, donor.getId());
        if (existingPledge.isPresent() && existingPledge.get().getStatus() != PledgeStatus.WITHDRAWN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already committed to this request");
        }
        DonationPledge pledge = existingPledge.orElseGet(() -> new DonationPledge(request, donor));
        pledge.setStatus(PledgeStatus.COMMITTED);
        return toPledgeResponse(pledgeRepository.save(pledge));
    }

    @Transactional
    @CacheEvict(value = "activeRequests", allEntries = true, beforeInvocation = false)
    public PledgeResponse withdrawPledge(String email, Long requestId) {
        DonorProfile donor = donorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
        BloodRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        if (request.getStatus() != RequestStatus.ACTIVE || !request.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("This blood request is no longer active");
        }
        DonationPledge pledge = pledgeRepository.findByRequestIdAndDonorId(requestId, donor.getId())
                .filter(existing -> existing.getStatus() == PledgeStatus.COMMITTED)
                .orElseThrow(() -> new ResourceNotFoundException("Committed pledge not found"));
        pledge.setStatus(PledgeStatus.WITHDRAWN);
        return toPledgeResponse(pledgeRepository.save(pledge));
    }

    @Transactional(readOnly = true)
    public List<PledgeResponse> pledgesForHospital(String email, Long requestId) {
        requestRepository.findByIdAndHospitalUserEmail(requestId, email)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        return pledgeRepository.findByRequestIdOrderByCreatedAtAsc(requestId)
                .stream().map(this::toPledgeResponse).toList();
    }

    @Transactional
    @CacheEvict(value = {"activeRequests", "availableDonors"}, allEntries = true, beforeInvocation = false)
    public PledgeResponse updatePledgeStatus(String hospitalEmail, Long requestId, Long pledgeId,
                                             PledgeStatus status) {
        if (status != PledgeStatus.FULFILLED && status != PledgeStatus.CANCELLED
                && status != PledgeStatus.NO_SHOW) {
            throw new IllegalArgumentException("Hospital pledge status must be FULFILLED, CANCELLED, or NO_SHOW");
        }
        BloodRequest request = requestRepository.findByIdAndHospitalUserEmail(requestId, hospitalEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Blood request not found"));
        if (request.getStatus() != RequestStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active requests can update pledge status");
        }
        DonationPledge pledge = pledgeRepository.findByIdAndRequestId(pledgeId, requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Pledge not found for this request"));
        if (pledge.getStatus() != PledgeStatus.COMMITTED) {
            throw new IllegalArgumentException("Only committed pledges can be updated");
        }

        pledge.setStatus(status);
        pledgeRepository.save(pledge);
        if (status == PledgeStatus.FULFILLED) {
            DonorProfile donor = pledge.getDonor();
            donor.recordDonation(LocalDate.now());
            donorRepository.save(donor);
            long fulfilledBags = pledgeRepository.countByRequestIdAndStatus(requestId, PledgeStatus.FULFILLED);
            if (fulfilledBags >= request.getQuantityBags()) {
                request.setStatus(RequestStatus.FULFILLED);
            }
        }
        PledgeResponse response = toPledgeResponse(pledge);
        notificationService.notifyPledgeStatus(pledge);
        return response;
    }

    private BloodRequestResponse toResponse(BloodRequest request) {
        return toResponse(request, false, null);
    }

    private BloodRequestResponse toResponse(BloodRequest request, boolean alreadyPledged,
                                             PledgeStatus myPledgeStatus) {
        long pledged = pledgeRepository.countByRequestIdAndStatusIn(request.getId(),
                List.of(PledgeStatus.COMMITTED, PledgeStatus.FULFILLED));
        HospitalProfile hospital = request.getHospital();
        return new BloodRequestResponse(request.getId(), request.getBloodType(), request.getGovernorate(),
                request.getCity(), request.getQuantityBags(), request.getUrgency(), hospital.getName(),
                hospital.getPhone(), request.getContactPhone(), request.getExpiresAt(), request.getStatus(),
                pledged, request.getCreatedAt(), alreadyPledged, myPledgeStatus);
    }

    private PledgeResponse toPledgeResponse(DonationPledge pledge) {
        DonorProfile donor = pledge.getDonor();
        return new PledgeResponse(pledge.getId(), donor.getFullName(), donor.getUser().getEmail(),
                donor.getPhone(), pledge.getStatus(), pledge.getCreatedAt());
    }
}
