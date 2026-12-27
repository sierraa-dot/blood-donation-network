package tn.bdn.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.PledgeStatus;

public interface DonationPledgeRepository extends JpaRepository<DonationPledge, Long> {
    boolean existsByRequestIdAndDonorIdAndStatus(Long requestId, Long donorId, PledgeStatus status);
    Optional<DonationPledge> findByRequestIdAndDonorId(Long requestId, Long donorId);
    Optional<DonationPledge> findByIdAndRequestId(Long id, Long requestId);
    List<DonationPledge> findByDonorIdOrderByCreatedAtDesc(Long donorId);
    List<DonationPledge> findByDonorIdAndStatusIn(Long donorId, List<PledgeStatus> statuses);
    List<DonationPledge> findByRequestIdOrderByCreatedAtAsc(Long requestId);
    List<DonationPledge> findByRequestIdAndStatusOrderByCreatedAtAsc(Long requestId, PledgeStatus status);

    @Query("select count(p) from DonationPledge p where p.request.id = :requestId and p.status = :status")
    long countByRequestIdAndStatus(@Param("requestId") Long requestId, @Param("status") PledgeStatus status);

    @Query("select count(p) from DonationPledge p where p.request.hospital.user.email = :email and p.status = :status")
    long countByHospitalEmailAndStatus(@Param("email") String email, @Param("status") PledgeStatus status);

    @Query("select count(p) from DonationPledge p where p.request.id = :requestId and p.status in :statuses")
    long countByRequestIdAndStatusIn(@Param("requestId") Long requestId,
                                     @Param("statuses") List<PledgeStatus> statuses);
}
