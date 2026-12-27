package tn.bdn.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.bdn.dto.request.AvailabilityRequest;
import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.DonorResponse;
import tn.bdn.dto.response.DonorPledgeHistoryResponse;
import tn.bdn.service.BloodRequestService;
import tn.bdn.service.DonorService;

@RestController
@RequestMapping("/api/donors/me")
public class DonorController {
    private final DonorService donorService;
    private final BloodRequestService requestService;

    public DonorController(DonorService donorService, BloodRequestService requestService) {
        this.donorService = donorService;
        this.requestService = requestService;
    }

    @GetMapping
    public DonorResponse profile(Principal principal) {
        return donorService.getProfile(principal.getName());
    }

    @PatchMapping("/availability")
    public DonorResponse setAvailability(Principal principal,
                                         @Valid @RequestBody AvailabilityRequest request) {
        return donorService.setAvailability(principal.getName(), request);
    }

    @GetMapping("/requests")
    public List<BloodRequestResponse> matchingRequests(Principal principal) {
        return requestService.matchingForDonor(principal.getName());
    }

    @GetMapping("/history")
    public List<DonorPledgeHistoryResponse> pledgeHistory(Principal principal) {
        return donorService.pledgeHistory(principal.getName());
    }
}
