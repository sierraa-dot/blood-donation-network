package tn.bdn.dto.response;

import java.time.Instant;

import tn.bdn.entity.BloodType;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.UrgencyLevel;

public record DonorPledgeHistoryResponse(Long id, String hospitalName, Governorate governorate,
                                         BloodType bloodType, UrgencyLevel urgency, PledgeStatus status,
                                         Instant createdAt, Instant fulfilledAt) {}