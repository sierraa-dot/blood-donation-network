package tn.bdn.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.UrgencyLevel;

public record CreateBloodRequest(
        @NotNull BloodType bloodType,
        @NotNull Governorate governorate,
        @NotBlank @Size(max = 100) String city,
        @Min(1) int quantityBags,
        @NotNull UrgencyLevel urgency,
        @NotBlank @Size(min = 8, max = 15) String contactPhone,
        @NotNull @Future Instant expiresAt
) {}
