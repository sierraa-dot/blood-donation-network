package tn.bdn.dto.request;

import jakarta.validation.constraints.NotNull;
import tn.bdn.entity.RequestStatus;

public record ChangeRequestStatusRequest(@NotNull RequestStatus status) {}
