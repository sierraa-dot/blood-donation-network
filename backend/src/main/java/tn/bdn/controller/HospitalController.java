package tn.bdn.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bdn.dto.request.ChangeRequestStatusRequest;
import tn.bdn.dto.request.CreateBloodRequest;
import tn.bdn.dto.request.UpdatePledgeStatusRequest;
import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.HospitalStatsResponse;
import tn.bdn.dto.response.PledgeResponse;
import tn.bdn.service.BloodRequestService;

@RestController
@RequestMapping("/api/hospital")
public class HospitalController {
    private final BloodRequestService requestService;

    public HospitalController(BloodRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public BloodRequestResponse createRequest(Principal principal,
                                               @Valid @RequestBody CreateBloodRequest request) {
        return requestService.create(principal.getName(), request);
    }

    @GetMapping("/requests")
    public List<BloodRequestResponse> listRequests(Principal principal) {
        return requestService.listForHospital(principal.getName());
    }

    @GetMapping("/stats")
    public HospitalStatsResponse stats(Principal principal) {
        return requestService.statsForHospital(principal.getName());
    }

    @GetMapping("/requests/{requestId}/pledges")
    public List<PledgeResponse> pledges(Principal principal, @PathVariable Long requestId) {
        return requestService.pledgesForHospital(principal.getName(), requestId);
    }

    @PatchMapping("/requests/{requestId}/pledges/{pledgeId}/status")
    public PledgeResponse updatePledgeStatus(Principal principal, @PathVariable Long requestId,
                                             @PathVariable Long pledgeId,
                                             @Valid @RequestBody UpdatePledgeStatusRequest request) {
        return requestService.updatePledgeStatus(principal.getName(), requestId, pledgeId, request.status());
    }

    @PatchMapping("/requests/{requestId}/status")
    public BloodRequestResponse changeStatus(Principal principal, @PathVariable Long requestId,
                                              @Valid @RequestBody ChangeRequestStatusRequest request) {
        return requestService.changeStatus(principal.getName(), requestId, request.status());
    }
}
