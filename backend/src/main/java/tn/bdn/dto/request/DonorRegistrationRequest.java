package tn.bdn.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.Governorate;

public record DonorRegistrationRequest(
        @NotBlank @Email @Size(max = 190) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 120) String fullName,
        @NotNull BloodType bloodType,
        @NotNull Governorate governorate,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(min = 8, max = 15) String phone,
        @PastOrPresent LocalDate lastDonationDate
) {}
