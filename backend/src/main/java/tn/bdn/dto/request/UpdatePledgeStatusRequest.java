package tn.bdn.dto.request;

import jakarta.validation.constraints.NotNull;
import tn.bdn.entity.PledgeStatus;

public record UpdatePledgeStatusRequest(@NotNull PledgeStatus status) {}