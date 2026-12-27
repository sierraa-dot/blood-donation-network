package tn.bdn.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.RequestStatus;
import tn.bdn.entity.UrgencyLevel;
import tn.bdn.entity.UserAccount;
import tn.bdn.entity.UserRole;
import tn.bdn.dto.response.HospitalStatsResponse;
import tn.bdn.repository.BloodRequestRepository;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;

class BloodRequestServiceTest {
    private final BloodRequestRepository requestRepository = mock(BloodRequestRepository.class);
    private final HospitalProfileRepository hospitalRepository = mock(HospitalProfileRepository.class);
    private final DonorProfileRepository donorRepository = mock(DonorProfileRepository.class);
    private final DonationPledgeRepository pledgeRepository = mock(DonationPledgeRepository.class);
        private final AlertNotificationService notificationService = mock(AlertNotificationService.class);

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
        ReflectionTestUtils.setField(request, "id", 2L);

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

    @Test
    void donorInCooldownReceivesConflictWithNextEligibleDate() {
                donor.recordDonation(LocalDate.now().minusDays(20));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.pledge("amina@example.tn", 2L));

        assertEquals(409, exception.getStatusCode().value());
        String reason = exception.getReason();
        assertTrue(reason != null && reason.contains("Vous pourrez donner à nouveau"));
        verify(pledgeRepository, never()).save(any(DonationPledge.class));
    }

    @Test
    void scheduledExpirationMarksPastActiveRequestsExpired() {
        BloodRequest expired = new BloodRequest(request.getHospital(), request.getBloodType(),
                request.getGovernorate(), request.getCity(), 1, request.getUrgency(),
                request.getContactPhone(), Instant.now().minusSeconds(60));
        when(requestRepository.findByStatusAndExpiresAtBeforeOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(RequestStatus.ACTIVE), any(Instant.class)))
                .thenReturn(java.util.List.of(expired));

        service.expireRequests();

        assertEquals(RequestStatus.EXPIRED, expired.getStatus());
        verify(requestRepository).saveAll(java.util.List.of(expired));
    }

    @Test
    void hospitalStatsAreScopedToTheAuthenticatedHospital() {
        when(requestRepository.countByHospitalUserEmailAndStatus("hospital@example.tn", RequestStatus.ACTIVE))
                .thenReturn(3L);
        when(requestRepository.countByHospitalUserEmailAndStatusAndUrgencyIn("hospital@example.tn",
                RequestStatus.ACTIVE, java.util.List.of(UrgencyLevel.URGENT, UrgencyLevel.CRITICAL)))
                .thenReturn(2L);
        when(pledgeRepository.countByHospitalEmailAndStatus("hospital@example.tn", PledgeStatus.COMMITTED))
                .thenReturn(4L);
        when(pledgeRepository.countByHospitalEmailAndStatus("hospital@example.tn", PledgeStatus.FULFILLED))
                .thenReturn(5L);

        HospitalStatsResponse stats = service.statsForHospital("hospital@example.tn");

        assertEquals(new HospitalStatsResponse(3, 2, 4, 5), stats);
    }

    @Test
    void matchingRequestsIncludeDonorSpecificCommittedState() {
        DonationPledge existing = new DonationPledge(request, donor);
        when(pledgeRepository.findByDonorIdAndStatusIn(1L,
                java.util.List.of(PledgeStatus.COMMITTED, PledgeStatus.FULFILLED))).thenReturn(java.util.List.of(existing));
        when(requestRepository.findByStatusAndGovernorateAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(tn.bdn.entity.RequestStatus.ACTIVE),
                org.mockito.ArgumentMatchers.eq(Governorate.SOUSSE), any(Instant.class)))
                .thenReturn(java.util.List.of(request));
        when(pledgeRepository.countByRequestIdAndStatusIn(2L,
                java.util.List.of(PledgeStatus.COMMITTED, PledgeStatus.FULFILLED))).thenReturn(1L);

        var response = service.matchingForDonor("amina@example.tn").get(0);

        assertEquals(2L, response.id());
        assertEquals(true, response.alreadyPledged());
        assertEquals(PledgeStatus.COMMITTED, response.myPledgeStatus());
    }

    @Test
    void donorCanWithdrawCommittedPledgeAndEvictsActiveRequestCache() throws Exception {
        DonationPledge existing = new DonationPledge(request, donor);
        when(pledgeRepository.findByRequestIdAndDonorId(2L, 1L)).thenReturn(Optional.of(existing));
        when(pledgeRepository.save(existing)).thenReturn(existing);

        var response = service.withdrawPledge("amina@example.tn", 2L);

        assertEquals(PledgeStatus.WITHDRAWN, response.status());
        verify(pledgeRepository).save(existing);
        CacheEvict cacheEvict = BloodRequestService.class
                .getMethod("withdrawPledge", String.class, Long.class).getAnnotation(CacheEvict.class);
        assertNotNull(cacheEvict);
        assertFalse(cacheEvict.beforeInvocation());
        assertEquals("activeRequests", cacheEvict.value()[0]);
        assertEquals(true, cacheEvict.allEntries());
    }

    @Test
    void hospitalFulfillmentRecordsDonationAndClosesSatisfiedRequest() throws Exception {
        DonationPledge existing = new DonationPledge(request, donor);
        ReflectionTestUtils.setField(existing, "id", 9L);
        when(requestRepository.findByIdAndHospitalUserEmail(2L, "hospital@example.tn"))
                .thenReturn(Optional.of(request));
        when(pledgeRepository.findByIdAndRequestId(9L, 2L)).thenReturn(Optional.of(existing));
        when(pledgeRepository.save(existing)).thenReturn(existing);
        when(pledgeRepository.countByRequestIdAndStatus(2L, PledgeStatus.FULFILLED)).thenReturn(2L);
        when(donorRepository.save(donor)).thenReturn(donor);

        var response = service.updatePledgeStatus("hospital@example.tn", 2L, 9L, PledgeStatus.FULFILLED);

        assertEquals(PledgeStatus.FULFILLED, response.status());
        assertEquals(tn.bdn.entity.RequestStatus.FULFILLED, request.getStatus());
        assertEquals(LocalDate.now(), donor.getLastDonationDate());
        assertEquals(LocalDate.now().plusDays(56), donor.getNextEligibleDate());
        assertFalse(donor.isAvailable());
        verify(donorRepository).save(donor);
        verify(notificationService).notifyPledgeStatus(existing);
        CacheEvict cacheEvict = BloodRequestService.class.getMethod("updatePledgeStatus",
                String.class, Long.class, Long.class, PledgeStatus.class).getAnnotation(CacheEvict.class);
        assertNotNull(cacheEvict);
        assertFalse(cacheEvict.beforeInvocation());
        assertEquals("activeRequests", cacheEvict.value()[0]);
        assertEquals(true, cacheEvict.allEntries());
    }
}
