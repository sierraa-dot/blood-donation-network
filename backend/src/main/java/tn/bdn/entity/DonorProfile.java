package tn.bdn.entity;

import java.time.LocalDate;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "donor_profiles", indexes = {
        @Index(name = "idx_donor_match", columnList = "blood_type, governorate, available")
})
public class DonorProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "blood_type", nullable = false, length = 20)
    private BloodType bloodType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Governorate governorate;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 30)
    private String phone;

    private LocalDate lastDonationDate;

    @Column(nullable = false)
    private boolean available;

    protected DonorProfile() {}

    public DonorProfile(UserAccount user, String fullName, BloodType bloodType, Governorate governorate,
                        String city, String phone, LocalDate lastDonationDate, boolean available) {
        this.user = user;
        this.fullName = fullName;
        this.bloodType = bloodType;
        this.governorate = governorate;
        this.city = city;
        this.phone = phone;
        this.lastDonationDate = lastDonationDate;
        this.available = available;
    }

    public Long getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getFullName() { return fullName; }
    public BloodType getBloodType() { return bloodType; }
    public Governorate getGovernorate() { return governorate; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public LocalDate getNextEligibleDate() {
        return lastDonationDate == null ? null : lastDonationDate.plusDays(56);
    }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public void recordDonation(LocalDate donationDate) {
        this.lastDonationDate = donationDate;
        this.available = false;
    }
    public void update(String city, String phone, LocalDate lastDonationDate) {
        this.city = city;
        this.phone = phone;
        this.lastDonationDate = lastDonationDate;
    }
}
