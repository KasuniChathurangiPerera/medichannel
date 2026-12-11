package com.medichannel.auth.service;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

import com.medichannel.audit.service.AuditLogService;
import com.medichannel.auth.dto.AuthResponse;
import com.medichannel.auth.dto.ChangePasswordRequest;
import com.medichannel.auth.dto.LoginRequest;
import com.medichannel.auth.dto.RegisterRequest;
import com.medichannel.auth.dto.UserProfileSummary;
import com.medichannel.patient.entity.Patient;
import com.medichannel.patient.repository.PatientRepository;
import com.medichannel.security.EncryptionService;
import com.medichannel.security.HmacService;
import com.medichannel.user.entity.Role;
import com.medichannel.user.entity.UserAccount;
import com.medichannel.user.repository.UserAccountRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final UserAccountRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final EncryptionService encryptionService;
    private final HmacService hmacService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(
            UserAccountRepository userRepository,
            PatientRepository patientRepository,
            PasswordEncoder passwordEncoder,
            EncryptionService encryptionService,
            HmacService hmacService,
            JwtService jwtService,
            AuditLogService auditLogService) {

        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
        this.encryptionService = encryptionService;
        this.hmacService = hmacService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        return register(request, null);
    }

    // PUBLIC REGISTRATION (always creates a CUSTOMER)
    @Transactional
    public AuthResponse register(RegisterRequest request, String remoteAddress) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String nic = request.nic()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        String emailHmac = hmacService.generateHmac(email);
        String nicHmac = hmacService.generateHmac(nic);

        if (userRepository.existsByEmailHmac(emailHmac)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email address is already registered"
            );
        }

        if (patientRepository.existsByNicHmac(nicHmac)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "NIC is already registered"
            );
        }

        UserAccount user = new UserAccount();
        user.setRole(Role.CUSTOMER.name());
        user.setEmailCiphertext(encryptionService.encrypt(email));
        user.setEmailHmac(emailHmac);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAccountStatus("ACTIVE");
        user.setFailedLoginAttempts((short) 0);
        user.setMustChangePassword(false);

        UserAccount savedUser = userRepository.saveAndFlush(user);

        Patient patient = new Patient();
        patient.setUserId(savedUser.getId());
        patient.setFullNameCiphertext(
                encryptionService.encrypt(request.fullName().trim())
        );
        patient.setNicCiphertext(
                encryptionService.encrypt(nic)
        );
        patient.setNicHmac(nicHmac);
        patient.setDateOfBirthCiphertext(
                encryptionService.encrypt(request.dateOfBirth().toString())
        );
        patient.setGender(request.gender().toUpperCase(Locale.ROOT));
        patient.setPhoneCiphertext(
                encryptionService.encrypt(request.phone().trim())
        );
        patient.setAddressCiphertext(
                encryptionService.encrypt(request.address().trim())
        );

        patientRepository.save(patient);

        auditLogService.record(
                savedUser.getId(),
                "CUSTOMER_REGISTERED",
                "USER",
                savedUser.getId(),
                remoteAddress
        );

        String token = jwtService.generateToken(
                savedUser.getId(),
                savedUser.getRole()
        );

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMillis() / 1000,
                savedUser.getId(),
                savedUser.getRole(),
                savedUser.isMustChangePassword()
        );
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse login(LoginRequest request) {
        return login(request, null);
    }

    // USER LOGIN
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse login(LoginRequest request, String remoteAddress) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String emailHmac = hmacService.generateHmac(email);

        UserAccount user = userRepository
                .findByEmailHmac(emailHmac)
                .orElseThrow(() -> {
                    auditLogService.record(null, "LOGIN_FAILED", "USER", null, remoteAddress);
                    return new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Invalid email or password"
                    );
                });

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        if ("LOCKED".equals(user.getAccountStatus())) {

            OffsetDateTime lockedUntil = user.getLockedUntil();

            if (lockedUntil == null || now.isBefore(lockedUntil)) {
                auditLogService.record(user.getId(), "LOGIN_FAILED_LOCKED", "USER", user.getId(), remoteAddress);
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                );
            }

            user.setAccountStatus("ACTIVE");
            user.setFailedLoginAttempts((short) 0);
            user.setLockedUntil(null);

            userRepository.save(user);
        }

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            auditLogService.record(user.getId(), "LOGIN_FAILED_INACTIVE", "USER", user.getId(), remoteAddress);
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash())) {

            short attempts = (short) Math.min(
                    user.getFailedLoginAttempts() + 1,
                    MAX_FAILED_ATTEMPTS
            );

            user.setFailedLoginAttempts(attempts);

            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setAccountStatus("LOCKED");
                user.setLockedUntil(now.plusMinutes(LOCK_MINUTES));
                auditLogService.record(user.getId(), "ACCOUNT_LOCKED", "USER", user.getId(), remoteAddress);
            } else {
                auditLogService.record(user.getId(), "LOGIN_FAILED", "USER", user.getId(), remoteAddress);
            }

            userRepository.save(user);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        user.setFailedLoginAttempts((short) 0);
        user.setLockedUntil(null);

        userRepository.save(user);

        auditLogService.record(user.getId(), "LOGIN_SUCCESS", "USER", user.getId(), remoteAddress);

        String token = jwtService.generateToken(
                user.getId(),
                user.getRole()
        );

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMillis() / 1000,
                user.getId(),
                user.getRole(),
                user.isMustChangePassword()
        );
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request, String remoteAddress) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is not active"
            );
        }

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        if (request.currentPassword().equals(request.newPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must differ from the current password"
            );
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        auditLogService.record(user.getId(), "PASSWORD_CHANGED", "USER", user.getId(), remoteAddress);
    }

    @Transactional(readOnly = true)
    public UserProfileSummary getCurrentUser(UUID userId) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));

        return new UserProfileSummary(
                user.getId(),
                user.getRole(),
                encryptionService.decrypt(user.getEmailCiphertext()),
                user.getAccountStatus(),
                user.isMustChangePassword()
        );
    }
}
