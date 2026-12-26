package tn.bdn.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.UrgencyLevel;

@Service
public class AlertNotificationService {
    private final DonorService donorService;
    private final SimpMessagingTemplate messagingTemplate;

    public AlertNotificationService(DonorService donorService,
                                    SimpMessagingTemplate messagingTemplate) {
        this.donorService = donorService;
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyMatchingDonors(BloodRequest request, BloodRequestResponse payload) {
        if (request.getUrgency() == UrgencyLevel.NORMAL) {
            return;
        }
        for (DonorResponse donor : donorService.availableByGovernorate(request.getGovernorate())) {
            if (donor.bloodType().canDonateTo(request.getBloodType())) {
                messagingTemplate.convertAndSendToUser(
                        donor.email(), "/queue/alerts", payload);
            }
        }
    }
}
