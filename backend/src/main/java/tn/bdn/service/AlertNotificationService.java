package tn.bdn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.dto.response.PledgeStatusNotification;
import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.UrgencyLevel;

@Service
public class AlertNotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AlertNotificationService.class);

    private final DonorService donorService;
    private final SimpMessagingTemplate messagingTemplate;

    public AlertNotificationService(DonorService donorService,
                                    SimpMessagingTemplate messagingTemplate) {
        this.donorService = donorService;
        this.messagingTemplate = messagingTemplate;
    }

    public int notifyMatchingDonors(BloodRequest request, BloodRequestResponse payload) {
        if (request.getUrgency() == UrgencyLevel.NORMAL) {
            return 0;
        }
        int notifiedDonors = 0;
        for (DonorResponse donor : donorService.availableByGovernorate(request.getGovernorate())) {
            if (donor.bloodType().canDonateTo(request.getBloodType())) {
                messagingTemplate.convertAndSendToUser(
                        donor.email(), "/queue/alerts", payload);
                notifiedDonors++;
            }
        }
        if (notifiedDonors == 0) {
            LOGGER.info("No available compatible donors for urgent blood request {}", request.getId());
        }
        return notifiedDonors;
    }

    public void notifyPledgeStatus(DonationPledge pledge) {
        if (pledge.getStatus() != PledgeStatus.FULFILLED && pledge.getStatus() != PledgeStatus.CANCELLED) {
            return;
        }
        messagingTemplate.convertAndSendToUser(pledge.getDonor().getUser().getEmail(), "/queue/pledge-updates",
                new PledgeStatusNotification(pledge.getRequest().getId(), pledge.getId(), pledge.getStatus(),
                        pledge.getRequest().getStatus()));
    }
}
