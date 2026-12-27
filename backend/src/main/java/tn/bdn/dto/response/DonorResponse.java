package tn.bdn.dto.response;

import java.time.LocalDate;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.Governorate;

public record DonorResponse(Long id, String fullName, String email, BloodType bloodType,
                            Governorate governorate, String city, String phone,
                            LocalDate lastDonationDate, boolean available,
                            LocalDate nextEligibleDate, long daysUntilEligible, boolean eligible) {}
