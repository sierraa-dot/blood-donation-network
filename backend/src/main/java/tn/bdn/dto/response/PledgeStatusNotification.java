package tn.bdn.dto.response;

import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.RequestStatus;

public record PledgeStatusNotification(Long requestId, Long pledgeId, PledgeStatus status,
                                       RequestStatus requestStatus) {}