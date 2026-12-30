package tn.bdn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "donation_pledges",
        uniqueConstraints = @UniqueConstraint(name = "uk_pledge_request_donor", columnNames = {"request_id", "donor_id"}),
        indexes = @Index(name = "idx_pledge_request_status", columnList = "request_id, status"))
public class DonationPledge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PledgeStatus status = PledgeStatus.COMMITTED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "fulfilled_at")
    private Instant fulfilledAt;

    protected DonationPledge() {}

    public DonationPledge(BloodRequest request, DonorProfile donor) {
        this.request = request;
        this.donor = donor;
    }

    public Long getId() { return id; }
    public BloodRequest getRequest() { return request; }
    public DonorProfile getDonor() { return donor; }
    public PledgeStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getFulfilledAt() { return fulfilledAt; }
    public void setStatus(PledgeStatus status) {
        setStatus(status, status == PledgeStatus.FULFILLED ? Instant.now() : null);
    }
    public void setStatus(PledgeStatus status, Instant fulfilledAt) {
        if (status == PledgeStatus.FULFILLED && fulfilledAt == null) {
            throw new IllegalArgumentException("A fulfilled pledge must have a fulfillment time");
        }
        this.status = status;
        this.fulfilledAt = status == PledgeStatus.FULFILLED ? fulfilledAt : null;
    }
}
