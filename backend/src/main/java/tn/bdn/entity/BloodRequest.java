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
import java.time.Instant;

@Entity
@Table(name = "blood_requests", indexes = {
        @Index(name = "idx_request_match", columnList = "blood_type, governorate, status, expires_at")
})
public class BloodRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    private HospitalProfile hospital;

    @Enumerated(EnumType.STRING)
    @Column(name = "blood_type", nullable = false, length = 20)
    private BloodType bloodType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Governorate governorate;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false)
    private int quantityBags;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UrgencyLevel urgency;

    @Column(nullable = false, length = 30)
    private String contactPhone;

    @Column(nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.ACTIVE;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected BloodRequest() {}

    public BloodRequest(HospitalProfile hospital, BloodType bloodType, Governorate governorate,
                        String city, int quantityBags, UrgencyLevel urgency,
                        String contactPhone, Instant expiresAt) {
        this.hospital = hospital;
        this.bloodType = bloodType;
        this.governorate = governorate;
        this.city = city;
        this.quantityBags = quantityBags;
        this.urgency = urgency;
        this.contactPhone = contactPhone;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public HospitalProfile getHospital() { return hospital; }
    public BloodType getBloodType() { return bloodType; }
    public Governorate getGovernorate() { return governorate; }
    public String getCity() { return city; }
    public int getQuantityBags() { return quantityBags; }
    public UrgencyLevel getUrgency() { return urgency; }
    public String getContactPhone() { return contactPhone; }
    public Instant getExpiresAt() { return expiresAt; }
    public RequestStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public void setStatus(RequestStatus status) { this.status = status; }
}
