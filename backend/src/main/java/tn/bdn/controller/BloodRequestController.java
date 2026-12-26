package tn.bdn.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.bdn.dto.response.BloodRequestResponse;
import tn.bdn.dto.response.PledgeResponse;
import tn.bdn.service.BloodRequestService;

@RestController
@RequestMapping("/api/requests")
public class BloodRequestController {
    private final BloodRequestService requestService;

    public BloodRequestController(BloodRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public List<BloodRequestResponse> listActive() {
        return requestService.listActive();
    }

    @GetMapping("/{requestId}")
    public BloodRequestResponse getActive(@PathVariable Long requestId) {
        return requestService.getActive(requestId);
    }

    @PostMapping("/{requestId}/pledges")
    @ResponseStatus(HttpStatus.CREATED)
    public PledgeResponse pledge(Principal principal, @PathVariable Long requestId) {
        return requestService.pledge(principal.getName(), requestId);
    }

    @DeleteMapping({"/{requestId}/pledges/me", "/{requestId}/pledge"})
    public PledgeResponse withdrawPledge(Principal principal, @PathVariable Long requestId) {
        return requestService.withdrawPledge(principal.getName(), requestId);
    }
}
