package tn.bdn.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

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
import tn.bdn.repository.BloodRequestRepository;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;

class BloodRequestServiceTest {
    private final BloodRequestRepository requestRepository = mock(BloodRequestRepository.class);
    private final HospitalProfileRepository hospitalRepository = mock(HospitalProfileRepository.class);
    private final DonorProfileRepository donorRepository = mock(DonorProfileRepository.class);
    private final DonationPledgeRepository pledgeRepository = mock(DonationPledgeRepository.class);
        private final AlertNotificationService notificationService = new AlertNotificationService(null, null);

    private BloodRequestService service;
    private DonorProfile donor;
    private BloodRequest request;

    @BeforeEach
    void setUp() {
        service = new BloodRequestService(requestRepository, hospitalRepository, donorRepository,
                pledgeRepository, notificationService);
        UserAccount donorUser = new UserAccount("amina@example.tn", "encoded", UserRole.DONOR);
        donor = new DonorProfile(donorUser, "Amina Ben Ali", BloodType.O_NEGATIVE,
                Governorate.SOUSSE, "Sousse", "+21620123456", LocalDate.now().minusMonths(4), true);
        ReflectionTestUtils.setField(donor, "id", 1L);

        UserAccount hospitalUser = new UserAccount("hospital@example.tn", "encoded", UserRole.HOSPITAL);
        HospitalProfile hospital = new HospitalProfile(hospitalUser, "Hôpital Farhat Hached",
                Governorate.SOUSSE, "Sousse", "+21673369000");
        request = new BloodRequest(hospital, BloodType.A_POSITIVE, Governorate.SOUSSE,
                "Sousse", 2, UrgencyLevel.URGENT, "+21673369010", Instant.now().plusSeconds(3600));

        when(donorRepository.findByUserEmail("amina@example.tn")).thenReturn(Optional.of(donor));
        when(requestRepository.findById(2L)).thenReturn(Optional.of(request));
        when(pledgeRepository.save(any(DonationPledge.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void firstPledgeSavesNewCommittedPledge() {
        when(pledgeRepository.findByRequestIdAndDonorId(2L, 1L)).thenReturn(Optional.empty());

        var response = service.pledge("amina@example.tn", 2L);

        assertEquals(PledgeStatus.COMMITTED, response.status());
        assertEquals("amina@example.tn", response.donorEmail());
        verify(pledgeRepository).save(any(DonationPledge.class));
    }

    @Test
    void existingCommittedPledgeReturnsConflictWithoutSavingAgain() {
        DonationPledge existing = new DonationPledge(request, donor);
        when(pledgeRepository.findByRequestIdAndDonorId(2L, 1L)).thenReturn(Optional.of(existing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.pledge("amina@example.tn", 2L));

        assertEquals(409, exception.getStatusCode().value());
        verify(pledgeRepository, never()).save(any(DonationPledge.class));
    }
}
