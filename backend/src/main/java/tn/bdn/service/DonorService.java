package tn.bdn.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.bdn.dto.request.AvailabilityRequest;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.exception.ResourceNotFoundException;
import tn.bdn.repository.DonorProfileRepository;

@Service
public class DonorService {
    private final DonorProfileRepository donorRepository;

    public DonorService(DonorProfileRepository donorRepository) {
        this.donorRepository = donorRepository;
    }

    @Transactional(readOnly = true)
    public DonorResponse getProfile(String email) {
        return toResponse(findDonor(email));
    }

    @Transactional
    @CacheEvict(value = {"availableDonors", "activeRequests"}, allEntries = true)
    public DonorResponse setAvailability(String email, AvailabilityRequest request) {
        DonorProfile donor = findDonor(email);
        if (request.available() && donor.getLastDonationDate() != null
                && donor.getLastDonationDate().plusMonths(3).isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Donors must wait at least three months after their last donation");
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
        return new DonorResponse(donor.getId(), donor.getFullName(), donor.getUser().getEmail(),
                donor.getBloodType(), donor.getGovernorate(), donor.getCity(), donor.getPhone(),
                donor.getLastDonationDate(), donor.isAvailable());
    }
}
