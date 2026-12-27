package tn.bdn.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.RequestStatus;
import tn.bdn.entity.UrgencyLevel;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
        long countByHospitalUserEmailAndStatus(String email, RequestStatus status);
        long countByHospitalUserEmailAndStatusAndUrgencyIn(String email, RequestStatus status,
                                                                                                           List<UrgencyLevel> urgencyLevels);
    List<BloodRequest> findByStatusAndExpiresAtAfterOrderByCreatedAtDesc(RequestStatus status, Instant now);
    List<BloodRequest> findByStatusAndExpiresAtBeforeOrderByCreatedAtDesc(RequestStatus status, Instant now);
    List<BloodRequest> findByHospitalUserEmailOrderByCreatedAtDesc(String email);
    List<BloodRequest> findByStatusAndGovernorateAndExpiresAtAfterOrderByCreatedAtDesc(
            RequestStatus status, Governorate governorate, Instant now);
    List<BloodRequest> findByStatusAndGovernorateAndExpiresAtBeforeOrderByCreatedAtDesc(
            RequestStatus status, Governorate governorate, Instant now);
    Optional<BloodRequest> findByIdAndHospitalUserEmail(Long id, String email);
}
