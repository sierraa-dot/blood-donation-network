package tn.bdn.service;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.dto.response.PledgeStatusNotification;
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

class AlertNotificationServiceTest {
    private final DonorService donorService = mock(DonorService.class);
    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final AlertNotificationService service = new AlertNotificationService(donorService, messagingTemplate);

    @Test
    void urgentRequestIsSentToMatchingAvailableDonorByJwtEmail() {
        DonorResponse donor = new DonorResponse(4L, "Amina Ben Ali", "amina@example.tn", BloodType.O_NEGATIVE,
                Governorate.SOUSSE, "Sousse", "+21620123456", null, true, null, 0, true);
        when(donorService.availableByGovernorate(Governorate.SOUSSE)).thenReturn(List.of(donor));
        BloodRequest request = request(UrgencyLevel.URGENT);
        BloodRequestResponse payload = requestPayload();

        int notified = service.notifyMatchingDonors(request, payload);

        assertEquals(1, notified);
        verify(messagingTemplate).convertAndSendToUser("amina@example.tn", "/queue/alerts", payload);
    }

    @Test
    void noAvailableMatchingDonorsProducesNoSend() {
        when(donorService.availableByGovernorate(Governorate.SOUSSE)).thenReturn(List.of());
        BloodRequest request = request(UrgencyLevel.CRITICAL);
        ReflectionTestUtils.setField(request, "id", 18L);

        int notified = service.notifyMatchingDonors(request, requestPayload());

        assertEquals(0, notified);
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void fulfilledPledgeUpdateIsSentToTheDonorsJwtEmail() {
        DonorProfile donor = donor();
        BloodRequest request = request(UrgencyLevel.URGENT);
        ReflectionTestUtils.setField(request, "id", 12L);
        DonationPledge pledge = new DonationPledge(request, donor);
        ReflectionTestUtils.setField(pledge, "id", 24L);
        pledge.setStatus(PledgeStatus.FULFILLED);

        service.notifyPledgeStatus(pledge);

        verify(messagingTemplate).convertAndSendToUser("amina@example.tn", "/queue/pledge-updates",
                new PledgeStatusNotification(12L, 24L, PledgeStatus.FULFILLED, RequestStatus.ACTIVE));
    }

    private BloodRequest request(UrgencyLevel urgency) {
        HospitalProfile hospital = new HospitalProfile(
                new UserAccount("hospital@example.tn", "encoded", UserRole.HOSPITAL),
                "Hôpital Farhat Hached", Governorate.SOUSSE, "Sousse", "+21673369000");
        return new BloodRequest(hospital, BloodType.A_POSITIVE, Governorate.SOUSSE, "Sousse", 1,
                urgency, "+21673369010", Instant.now().plusSeconds(3600));
    }

    private BloodRequestResponse requestPayload() {
        return new BloodRequestResponse(12L, BloodType.A_POSITIVE, Governorate.SOUSSE, "Sousse", 1,
                UrgencyLevel.URGENT, "Hôpital Farhat Hached", "+21673369000", "+21673369010",
                Instant.now().plusSeconds(3600), RequestStatus.ACTIVE, 0, Instant.now(), false, null);
    }

    private DonorProfile donor() {
        return new DonorProfile(new UserAccount("amina@example.tn", "encoded", UserRole.DONOR),
                "Amina Ben Ali", BloodType.O_NEGATIVE, Governorate.SOUSSE, "Sousse", "+21620123456", null, true);
    }
}