package tn.bdn.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bdn.dto.request.AvailabilityRequest;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.dto.response.DonorPledgeHistoryResponse;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.exception.ResourceNotFoundException;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;

@Service
public class DonorService {
    private final DonorProfileRepository donorRepository;
    private final DonationPledgeRepository pledgeRepository;

    public DonorService(DonorProfileRepository donorRepository, DonationPledgeRepository pledgeRepository) {
        this.donorRepository = donorRepository;
        this.pledgeRepository = pledgeRepository;
    }

    @Transactional(readOnly = true)
    public DonorResponse getProfile(String email) {
        return toResponse(findDonor(email));
    }

    @Transactional(readOnly = true)
    public List<DonorPledgeHistoryResponse> pledgeHistory(String email) {
        DonorProfile donor = findDonor(email);
        return pledgeRepository.findByDonorIdOrderByCreatedAtDesc(donor.getId()).stream()
                .map(pledge -> new DonorPledgeHistoryResponse(pledge.getId(),
                        pledge.getRequest().getHospital().getName(), pledge.getRequest().getGovernorate(),
                        pledge.getRequest().getBloodType(), pledge.getRequest().getUrgency(), pledge.getStatus(),
                        pledge.getCreatedAt(), pledge.getFulfilledAt()))
                .toList();
    }

    @Transactional
    @CacheEvict(value = {"availableDonors", "activeRequests"}, allEntries = true)
    public DonorResponse setAvailability(String email, AvailabilityRequest request) {
        DonorProfile donor = findDonor(email);
        LocalDate nextEligibleDate = donor.getNextEligibleDate();
        if (request.available() && nextEligibleDate != null && nextEligibleDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Vous pourrez donner à nouveau à partir du "
                    + nextEligibleDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ".");
        }
        donor.setAvailable(request.available());
        return toResponse(donor);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "availableDonors", key = "#governorate.name()")
    public List<DonorResponse> availableByGovernorate(Governorate governorate) {
        return donorRepository.findByAvailableTrueAndGovernorate(governorate).stream()
                .map(this::toResponse).toList();
    }

    private DonorProfile findDonor(String email) {
        return donorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found"));
    }

    public DonorResponse toResponse(DonorProfile donor) {
        LocalDate nextEligibleDate = donor.getNextEligibleDate();
        long daysUntilEligible = nextEligibleDate == null ? 0
                : Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), nextEligibleDate));
        return new DonorResponse(donor.getId(), donor.getFullName(), donor.getUser().getEmail(),
                donor.getBloodType(), donor.getGovernorate(), donor.getCity(), donor.getPhone(),
                donor.getLastDonationDate(), donor.isAvailable(), nextEligibleDate, daysUntilEligible,
                daysUntilEligible == 0);
    }
}
