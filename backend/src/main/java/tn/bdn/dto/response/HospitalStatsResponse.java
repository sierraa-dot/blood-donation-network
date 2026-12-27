package tn.bdn.dto.response;

public record HospitalStatsResponse(long activeRequests, long urgentRequests,
                                    long committedPledges, long fulfilledPledges) {}