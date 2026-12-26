package tn.bdn.config;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import tn.bdn.entity.BloodRequest;
import tn.bdn.entity.BloodType;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.Governorate;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.UrgencyLevel;
import tn.bdn.entity.UserAccount;
import tn.bdn.entity.UserRole;
import tn.bdn.repository.BloodRequestRepository;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;
import tn.bdn.repository.UserAccountRepository;

@Configuration
public class DataInitializer {
    @Bean
    @ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
    CommandLineRunner seedData(UserAccountRepository users, DonorProfileRepository donors,
                               HospitalProfileRepository hospitals, BloodRequestRepository requests,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            if (users.count() > 0) {
                return;
            }
            String demoPassword = passwordEncoder.encode("TunisiaDemo2026!");

            UserAccount farhatUser = users.save(new UserAccount("contact@farhat-hached.tn", demoPassword, UserRole.HOSPITAL));
            HospitalProfile farhat = hospitals.save(new HospitalProfile(farhatUser, "Hôpital Farhat Hached",
                    Governorate.SOUSSE, "Sousse", "+216 73 369 000"));

            UserAccount mongiUser = users.save(new UserAccount("bloodbank@mongi-slim.tn", demoPassword, UserRole.HOSPITAL));
            hospitals.save(new HospitalProfile(mongiUser, "Centre Hospitalier Universitaire Mongi Slim",
                    Governorate.TUNIS, "La Marsa", "+216 71 576 000"));

            donors.save(new DonorProfile(users.save(new UserAccount("amina.benali@example.tn", demoPassword, UserRole.DONOR)),
                    "Amina Ben Ali", BloodType.O_NEGATIVE, Governorate.SOUSSE, "Sousse", "+216 20 123 456",
                    LocalDate.now().minusMonths(8), true));
            donors.save(new DonorProfile(users.save(new UserAccount("youssef.trabelsi@example.tn", demoPassword, UserRole.DONOR)),
                    "Youssef Trabelsi", BloodType.A_POSITIVE, Governorate.MONASTIR, "Monastir", "+216 22 234 567",
                    LocalDate.now().minusMonths(6), true));
            donors.save(new DonorProfile(users.save(new UserAccount("sara.mansour@example.tn", demoPassword, UserRole.DONOR)),
                    "Sara Mansour", BloodType.B_POSITIVE, Governorate.TUNIS, "Tunis", "+216 55 345 678",
                    null, false));

            requests.save(new BloodRequest(farhat, BloodType.O_NEGATIVE, Governorate.SOUSSE, "Sousse",
                    2, UrgencyLevel.CRITICAL, "+216 73 369 010", Instant.now().plusSeconds(48 * 60 * 60)));
            requests.save(new BloodRequest(farhat, BloodType.A_POSITIVE, Governorate.SOUSSE, "Sousse",
                    4, UrgencyLevel.URGENT, "+216 73 369 011", Instant.now().plusSeconds(5 * 24 * 60 * 60)));
        };
    }
}
