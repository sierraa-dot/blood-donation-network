package tn.bdn.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUserEmail(String email);
    List<DonorProfile> findByAvailableTrueAndGovernorate(Governorate governorate);
}
