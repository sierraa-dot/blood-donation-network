package tn.bdn.dto.response;

import java.time.Instant;

import tn.bdn.entity.BloodType;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.RequestStatus;
import tn.bdn.entity.UrgencyLevel;

public record BloodRequestResponse(Long id, BloodType bloodType, Governorate governorate,
                                   String city, int quantityBags, UrgencyLevel urgency,
                                   String hospitalName, String hospitalPhone, String contactPhone,
                                   Instant expiresAt, RequestStatus status, long pledgedDonors,
                                   Instant createdAt, boolean alreadyPledged, PledgeStatus myPledgeStatus) {}
