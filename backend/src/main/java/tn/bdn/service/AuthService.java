package tn.bdn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.bdn.dto.request.DonorRegistrationRequest;
import tn.bdn.dto.request.HospitalRegistrationRequest;
import tn.bdn.dto.response.AuthResponse;
import tn.bdn.entity.DonorProfile;
import tn.bdn.entity.HospitalProfile;
import tn.bdn.entity.UserAccount;
import tn.bdn.entity.UserRole;
import tn.bdn.repository.DonorProfileRepository;
import tn.bdn.repository.HospitalProfileRepository;
import tn.bdn.repository.UserAccountRepository;
import tn.bdn.security.JwtService;

@Service
public class AuthService {
    private final UserAccountRepository userRepository;
    private final DonorProfileRepository donorRepository;
    private final HospitalProfileRepository hospitalRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserAccountRepository userRepository, DonorProfileRepository donorRepository,
                       HospitalProfileRepository hospitalRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.donorRepository = donorRepository;
        this.hospitalRepository = hospitalRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerDonor(DonorRegistrationRequest request) {
        UserAccount user = createUser(request.email(), request.password(), UserRole.DONOR);
        donorRepository.save(new DonorProfile(user, request.fullName(), request.bloodType(),
                request.governorate(), request.city(), request.phone(), request.lastDonationDate(), false));
        return tokenFor(user);
    }

    @Transactional
    public AuthResponse registerHospital(HospitalRegistrationRequest request) {
        UserAccount user = createUser(request.email(), request.password(), UserRole.HOSPITAL);
        hospitalRepository.save(new HospitalProfile(user, request.hospitalName(), request.governorate(),
                request.city(), request.phone()));
        return tokenFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String email, String password) {
        UserAccount user = userRepository.findByEmail(email.toLowerCase(java.util.Locale.ROOT))
                .filter(account -> passwordEncoder.matches(password, account.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return tokenFor(user);
    }

    private UserAccount createUser(String email, String password, UserRole role) {
        String normalizedEmail = email.toLowerCase(java.util.Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        return userRepository.save(new UserAccount(normalizedEmail, passwordEncoder.encode(password), role));
    }

    private AuthResponse tokenFor(UserAccount user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", user.getRole(), user.getEmail());
    }
}
