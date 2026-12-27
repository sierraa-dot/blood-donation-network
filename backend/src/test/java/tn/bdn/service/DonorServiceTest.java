package tn.bdn.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import tn.bdn.dto.response.DonorPledgeHistoryResponse;
import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.UrgencyLevel;
import tn.bdn.entity.UserAccount;
import tn.bdn.entity.UserRole;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;

class DonorServiceTest {
    private final DonorProfileRepository donorRepository = mock(DonorProfileRepository.class);
    private final DonationPledgeRepository pledgeRepository = mock(DonationPledgeRepository.class);
    private final DonorService service = new DonorService(donorRepository, pledgeRepository);

    @Test
    void pledgeHistoryReturnsDonationAndRequestDetailsForAuthenticatedDonor() {
        DonorProfile donor = new DonorProfile(new UserAccount("amina@example.tn", "encoded", UserRole.DONOR),
                "Amina Ben Ali", BloodType.O_NEGATIVE, Governorate.SOUSSE, "Sousse", "+21620123456", null, true);
        ReflectionTestUtils.setField(donor, "id", 5L);
        HospitalProfile hospital = new HospitalProfile(
                new UserAccount("hospital@example.tn", "encoded", UserRole.HOSPITAL),
                "Hôpital Farhat Hached", Governorate.SOUSSE, "Sousse", "+21673369000");
        BloodRequest request = new BloodRequest(hospital, BloodType.A_POSITIVE, Governorate.SOUSSE, "Sousse", 2,
                UrgencyLevel.URGENT, "+21673369010", Instant.parse("2026-12-31T12:00:00Z"));
        DonationPledge pledge = new DonationPledge(request, donor);
        pledge.setStatus(PledgeStatus.FULFILLED);
        Instant fulfilledAt = Instant.parse("2026-12-27T10:15:00Z");
        ReflectionTestUtils.setField(pledge, "fulfilledAt", fulfilledAt);
        ReflectionTestUtils.setField(pledge, "id", 19L);
        when(donorRepository.findByUserEmail("amina@example.tn")).thenReturn(Optional.of(donor));
        when(pledgeRepository.findByDonorIdOrderByCreatedAtDesc(5L)).thenReturn(List.of(pledge));

        List<DonorPledgeHistoryResponse> history = service.pledgeHistory("amina@example.tn");

        assertEquals(1, history.size());
        assertEquals(new DonorPledgeHistoryResponse(19L, "Hôpital Farhat Hached", Governorate.SOUSSE,
                BloodType.A_POSITIVE, UrgencyLevel.URGENT, PledgeStatus.FULFILLED,
                pledge.getCreatedAt(), fulfilledAt), history.get(0));
    }
}