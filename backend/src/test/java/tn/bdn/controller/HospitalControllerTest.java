package tn.bdn.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;

import org.junit.jupiter.api.Test;

import tn.bdn.dto.response.HospitalStatsResponse;
import tn.bdn.service.BloodRequestService;

class HospitalControllerTest {
    private final BloodRequestService requestService = mock(BloodRequestService.class);
    private final HospitalController controller = new HospitalController(requestService);

    @Test
    void statsAreLoadedForTheAuthenticatedHospital() {
        Principal principal = () -> "hospital@example.tn";
        HospitalStatsResponse expected = new HospitalStatsResponse(3, 2, 4, 5);
        when(requestService.statsForHospital(principal.getName())).thenReturn(expected);

        HospitalStatsResponse actual = controller.stats(principal);

        assertEquals(expected, actual);
        verify(requestService).statsForHospital("hospital@example.tn");
    }
}
