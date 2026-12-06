
package com.clinic.management.account.service;

import com.clinic.management.account.dto.GeneratedAccountToken;
import com.clinic.management.account.entity.AccountToken;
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
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class PatientAccountLinkingService {

    private final PatientRepository patientRepository;
    private final UserAccountRepository userAccountRepository;
    private final AccountTokenService accountTokenService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    public PatientAccountLinkingService(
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
    public void requestLink(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (normalizedEmail.length() > 254) {
            return;
        }

        Patient patient = patientRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        // Do not reveal whether a patient record exists.
        if (patient == null
                || !patient.isActive()
                || patient.getUserAccount() != null
                || userAccountRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        GeneratedAccountToken generatedToken =
                accountTokenService.generateForPatient(
                        patient,
                        AccountTokenType.EMAIL_VERIFICATION
                );

        eventPublisher.publishEvent(
                new PatientAccountLinkingEvent(
                        normalizedEmail,
                        generatedToken.rawToken(),
                        generatedToken.expiresAt()
                )
        );
    }

    @Transactional
    public void completeLink(
            String rawToken,
            String rawPassword,
            String confirmPassword
    ) {

        validatePassword(rawPassword);

        if (confirmPassword == null
                || !rawPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Password confirmation does not match."
            );
        }

        // Validate first to identify the patient without consuming the token.
        AccountToken validatedToken = accountTokenService.validateToken(
                rawToken,
                AccountTokenType.EMAIL_VERIFICATION
        );

        if (validatedToken.getPatient() == null
                || validatedToken.getUserAccount() != null) {
            throw new IllegalArgumentException(
                    "Invalid patient account-linking token."
            );
        }

        Long patientId = validatedToken.getPatient().getPatientId();

        // Lock the patient before consuming the token.
        Patient lockedPatient = patientRepository
                .findByIdForUpdate(patientId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Patient record was not found."
                ));

        if (!lockedPatient.isActive()) {
            throw new IllegalArgumentException(
                    "This patient record is inactive."
            );
        }

        if (lockedPatient.getUserAccount() != null) {
            throw new IllegalStateException(
                    "This patient already has a linked online account."
            );
        }

        // Consume the token under lock. The entire operation is transactional.
        AccountToken consumedToken = accountTokenService.consumeToken(
                rawToken,
                AccountTokenType.EMAIL_VERIFICATION
        );

        if (consumedToken.getPatient() == null
                || !patientId.equals(
                consumedToken.getPatient().getPatientId()
        )) {
            throw new IllegalArgumentException(
                    "The verification token does not match this patient."
            );
        }

        String email = lockedPatient.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userAccountRepository.existsByEmail(email)) {
            throw new IllegalStateException(
                    "An online account already exists for this email address."
            );
        }

        UserAccount account = new UserAccount(
                email,
                passwordEncoder.encode(rawPassword),
                UserRole.PATIENT,
                true
        );

        UserAccount savedAccount = userAccountRepository.save(account);

        // Attach the account to the EXISTING patient record.
        lockedPatient.setEmail(email);
        lockedPatient.setUserAccount(savedAccount);
        lockedPatient.setEmailVerifiedAt(LocalDateTime.now());

        patientRepository.save(lockedPatient);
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
}
