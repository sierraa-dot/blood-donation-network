package tn.bdn.dto.response;

import java.time.Instant;
import tn.bdn.entity.PledgeStatus;

public record PledgeResponse(Long id, String donorName, String donorEmail, String donorPhone,
                             PledgeStatus status, Instant createdAt) {}
