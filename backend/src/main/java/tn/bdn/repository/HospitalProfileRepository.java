package tn.bdn.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.bdn.entity.HospitalProfile;

public interface HospitalProfileRepository extends JpaRepository<HospitalProfile, Long> {
    Optional<HospitalProfile> findByUserEmail(String email);
}
