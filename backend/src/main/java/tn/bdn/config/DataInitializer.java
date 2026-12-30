package tn.bdn.config;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.DonationPledge;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.PledgeStatus;
import tn.bdn.entity.RequestStatus;
import tn.bdn.entity.UrgencyLevel;
import tn.bdn.entity.UserAccount;
import tn.bdn.entity.UserRole;
import tn.bdn.repository.BloodRequestRepository;
import tn.bdn.repository.DonationPledgeRepository;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;
import tn.bdn.repository.UserAccountRepository;

@Configuration
public class DataInitializer {
    private static final String DEMO_PASSWORD = "TunisiaDemo2026!";

    @Bean
    @ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
    CommandLineRunner seedData(UserAccountRepository users, DonorProfileRepository donors,
                               HospitalProfileRepository hospitals, BloodRequestRepository requests,
                               DonationPledgeRepository pledges, PasswordEncoder passwordEncoder) {
        return args -> {
            Instant now = Instant.now();
            LocalDate donationDate = LocalDate.now().minusDays(20);

            HospitalProfile farhat = hospital(users, hospitals, passwordEncoder,
                    "contact@farhat-hached.tn", "Hôpital Farhat Hached", Governorate.SOUSSE,
                    "Sousse", "+216 73 369 000");
            HospitalProfile mongi = hospital(users, hospitals, passwordEncoder,
                    "bloodbank@mongi-slim.tn", "Centre Hospitalier Universitaire Mongi Slim",
                    Governorate.TUNIS, "La Marsa", "+216 71 576 000");
            HospitalProfile gafsa = hospital(users, hospitals, passwordEncoder,
                    "contact@gafsa-hospital.tn", "Hôpital Régional de Gafsa", Governorate.GAFSA,
                    "Gafsa", "+216 76 211 000");

            DonorProfile amina = donor(users, donors, passwordEncoder, "amina.benali@example.tn",
                    "Amina Ben Ali", BloodType.O_NEGATIVE, Governorate.SOUSSE, "Sousse",
                    "+216 20 123 456", LocalDate.now().minusMonths(8), true);
            DonorProfile youssef = donor(users, donors, passwordEncoder, "youssef.trabelsi@example.tn",
                    "Youssef Trabelsi", BloodType.A_POSITIVE, Governorate.MONASTIR, "Monastir",
                    "+216 22 234 567", donationDate, false);
            DonorProfile sara = donor(users, donors, passwordEncoder, "sara.mansour@example.tn",
                    "Sara Mansour", BloodType.B_POSITIVE, Governorate.TUNIS, "Tunis",
                    "+216 55 345 678", null, true);

            BloodRequest critical = request(requests, farhat, "contact@farhat-hached.tn",
                    BloodType.O_NEGATIVE, "Sousse",
                    2, UrgencyLevel.CRITICAL, "+216 73 369 010", now.plusSeconds(2 * 86400L),
                    RequestStatus.ACTIVE);
            request(requests, farhat, "contact@farhat-hached.tn", BloodType.A_POSITIVE, "Sousse",
                    4, UrgencyLevel.URGENT, "+216 73 369 011", now.plusSeconds(5 * 86400L),
                    RequestStatus.ACTIVE);
            BloodRequest normal = request(requests, mongi, "bloodbank@mongi-slim.tn",
                    BloodType.B_POSITIVE, "La Marsa",
                    2, UrgencyLevel.NORMAL, "+216 71 576 010", now.plusSeconds(6 * 86400L),
                    RequestStatus.ACTIVE);
            BloodRequest gafsaUrgent = request(requests, gafsa, "contact@gafsa-hospital.tn",
                    BloodType.O_NEGATIVE, "Gafsa",
                    3, UrgencyLevel.URGENT, "+216 76 211 010", now.plusSeconds(4 * 86400L),
                    RequestStatus.ACTIVE);
            BloodRequest fulfilled = request(requests, mongi, "bloodbank@mongi-slim.tn",
                    BloodType.A_POSITIVE, "Tunis",
                    1, UrgencyLevel.NORMAL, "+216 71 576 011", now.plusSeconds(86400L),
                    RequestStatus.FULFILLED);
            request(requests, farhat, "contact@farhat-hached.tn", BloodType.B_POSITIVE,
                    "Sousse", 1, UrgencyLevel.NORMAL,
                    "+216 73 369 012", now.plusSeconds(86400L), RequestStatus.CANCELLED);

            committedPledge(pledges, critical, amina);
            committedPledge(pledges, normal, sara);
            fulfilledPledge(pledges, fulfilled, youssef, donationDate);
            committedPledge(pledges, gafsaUrgent, amina);
        };
    }

    private UserAccount user(UserAccountRepository users, PasswordEncoder passwordEncoder,
                             String email, UserRole role) {
        return users.findByEmail(email).map(existing -> {
            if (existing.getRole() != role) {
                throw new IllegalStateException("Demo account has an unexpected role: " + email);
            }
            return existing;
        }).orElseGet(() -> users.save(new UserAccount(email,
                passwordEncoder.encode(DEMO_PASSWORD), role)));
    }

    private HospitalProfile hospital(UserAccountRepository users, HospitalProfileRepository hospitals,
                                     PasswordEncoder passwordEncoder, String email, String name,
                                     Governorate governorate, String city, String phone) {
        UserAccount account = user(users, passwordEncoder, email, UserRole.HOSPITAL);
        return hospitals.findByUserEmail(email)
                .orElseGet(() -> hospitals.save(new HospitalProfile(account, name, governorate, city, phone)));
    }

    private DonorProfile donor(UserAccountRepository users, DonorProfileRepository donors,
                               PasswordEncoder passwordEncoder, String email, String name, BloodType bloodType,
                               Governorate governorate, String city, String phone, LocalDate lastDonationDate,
                               boolean available) {
        UserAccount account = user(users, passwordEncoder, email, UserRole.DONOR);
        DonorProfile profile = donors.findByUserEmail(email).orElseGet(() ->
                new DonorProfile(account, name, bloodType, governorate, city, phone,
                        lastDonationDate, available));
        profile.update(city, phone, lastDonationDate);
        profile.setAvailable(available);
        return donors.save(profile);
    }

    private BloodRequest request(BloodRequestRepository requests, HospitalProfile hospital, String hospitalEmail,
                                 BloodType bloodType, String city, int quantity, UrgencyLevel urgency, String phone,
                                 Instant expiresAt, RequestStatus status) {
        BloodRequest request = requests.findByHospitalUserEmailOrderByCreatedAtDesc(hospitalEmail).stream()
                .filter(existing -> existing.getBloodType() == bloodType
                        && existing.getCity().equals(city) && existing.getUrgency() == urgency)
                .findFirst()
                .orElseGet(() -> requests.save(new BloodRequest(hospital, bloodType, hospital.getGovernorate(),
                        city, quantity, urgency, phone, expiresAt)));
        request.setExpiresAt(expiresAt);
        request.setStatus(status);
        return requests.save(request);
    }

    private void committedPledge(DonationPledgeRepository pledges, BloodRequest request, DonorProfile donor) {
        DonationPledge pledge = pledges.findByRequestIdAndDonorId(request.getId(), donor.getId())
                .orElseGet(() -> new DonationPledge(request, donor));
        if (pledge.getStatus() != PledgeStatus.COMMITTED) {
            pledge.setStatus(PledgeStatus.COMMITTED);
        }
        pledges.save(pledge);
    }

    private void fulfilledPledge(DonationPledgeRepository pledges, BloodRequest request, DonorProfile donor,
                                 LocalDate donationDate) {
        DonationPledge pledge = pledges.findByRequestIdAndDonorId(request.getId(), donor.getId())
                .orElseGet(() -> new DonationPledge(request, donor));
        pledge.setStatus(PledgeStatus.FULFILLED, donationDate.atStartOfDay(ZoneOffset.UTC).toInstant());
        pledges.save(pledge);
    }
}
