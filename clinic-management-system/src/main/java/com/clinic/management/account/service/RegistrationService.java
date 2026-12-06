
package com.clinic.management.account.service;

import com.clinic.management.account.dto.GeneratedAccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class RegistrationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
    );

    private final PatientRepository patientRepository;
    private final UserAccountRepository userAccountRepository;
    private final AccountTokenService accountTokenService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    public RegistrationService(
            PatientRepository patientRepository,
            UserAccountRepository userAccountRepository,
            AccountTokenService accountTokenService,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher
    ) {
        this.patientRepository = patientRepository;
        this.userAccountRepository = userAccountRepository;
        this.accountTokenService = accountTokenService;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void registerPatient(
            Patient patient,
            String rawPassword
    ) {
        if (patient == null) {
            throw new IllegalArgumentException(
                    "Patient information is required."
            );
        }

        validatePatient(patient);
        validatePassword(rawPassword);

        String email = normalizeEmail(patient.getEmail());
        String phone = patient.getPhone().trim();

        if (userAccountRepository.existsByEmail(email)
                || patientRepository.existsByEmailIgnoreCase(email)
                || patientRepository.existsByPendingEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "This email address is already registered or pending verification."
            );
        }

        if (patientRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException(
                    "This phone number is already registered."
            );
        }

        patient.setEmail(email);
        patient.setPhone(phone);
        patient.setUserAccount(null);
        patient.setEmailVerifiedAt(null);
        patient.setActive(true);

        Patient savedPatient = patientRepository.save(patient);

        UserAccount account = new UserAccount(
                email,
                passwordEncoder.encode(rawPassword),
                UserRole.PATIENT,
                false
        );

        UserAccount savedAccount =
                userAccountRepository.save(account);

        savedPatient.setUserAccount(savedAccount);
        patientRepository.save(savedPatient);

        GeneratedAccountToken generatedToken =
                accountTokenService.generateForAccount(
                        savedAccount,
                        AccountTokenType.EMAIL_VERIFICATION
                );

        eventPublisher.publishEvent(
                new PatientRegistrationEvent(
                        savedAccount.getUserAccountId(),
                        email,
                        generatedToken.rawToken(),
                        generatedToken.expiresAt()
                )
        );
    }

    private void validatePatient(Patient patient) {

        if (patient.getFullName() == null
                || patient.getFullName().isBlank()) {
            throw new IllegalArgumentException(
                    "Full name is required."
            );
        }

        if (patient.getEmail() == null
                || patient.getEmail().isBlank()
                || patient.getEmail().trim().length() > 254
                || !EMAIL_PATTERN.matcher(
                patient.getEmail().trim()
        ).matches()) {
            throw new IllegalArgumentException(
                    "A valid email address is required."
            );
        }

        if (patient.getPhone() == null
                || patient.getPhone().isBlank()
                || patient.getPhone().trim().length() > 20) {
            throw new IllegalArgumentException(
                    "A valid phone number is required."
            );
        }

        if (patient.getDateOfBirth() == null
                || !patient.getDateOfBirth().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "A valid date of birth is required."
            );
        }

        if (patient.getGender() == null) {
            throw new IllegalArgumentException(
                    "Gender is required."
            );
        }

        if (patient.getAddress() != null
                && patient.getAddress().length() > 255) {
            throw new IllegalArgumentException(
                    "Address cannot exceed 255 characters."
            );
        }
    }

    private void validatePassword(String password) {

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password is required."
            );
        }

        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes < 8 || passwordBytes > 72) {
            throw new IllegalArgumentException(
                    "Password must contain between 8 and 72 UTF-8 bytes."
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
