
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@Transactional
public class EmailChangeService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
    );

    private final AccountTokenService accountTokenService;
    private final UserAccountRepository userAccountRepository;
    private final PatientRepository patientRepository;
    private final ApplicationEventPublisher eventPublisher;

    public EmailChangeService(
            AccountTokenService accountTokenService,
            UserAccountRepository userAccountRepository,
            PatientRepository patientRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.accountTokenService = accountTokenService;
        this.userAccountRepository = userAccountRepository;
        this.patientRepository = patientRepository;
        this.eventPublisher = eventPublisher;
    }

    public void requestEmailChange(
            Long userAccountId,
            String newEmail
    ) {
        if (userAccountId == null) {
            throw new IllegalArgumentException(
                    "Authenticated account is required."
            );
        }

        if (newEmail == null || newEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "New email address is required."
            );
        }

        String normalizedEmail = newEmail.trim()
                .toLowerCase(Locale.ROOT);

        validateEmail(normalizedEmail);

        // Always lock account before patient.
        UserAccount account = userAccountRepository
                .findByIdForUpdate(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User account not found."
                ));

        if (account.getRole() != UserRole.PATIENT) {
            throw new IllegalArgumentException(
                    "Only patient accounts can change their email."
            );
        }

        if (!account.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive accounts cannot change their email."
            );
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(
                        userAccountId
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Linked patient profile not found."
                ));

        Patient lockedPatient = patientRepository
                .findByIdForUpdate(patient.getPatientId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Linked patient profile not found."
                ));

        if (lockedPatient.getUserAccount() == null
                || !lockedPatient.getUserAccount()
                .getUserAccountId().equals(userAccountId)) {
            throw new IllegalStateException(
                    "Patient and account relationship is inconsistent."
            );
        }

        if (!lockedPatient.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive patient profiles cannot change their email."
            );
        }

        if (!account.getEmail().equalsIgnoreCase(
                lockedPatient.getEmail())) {
            throw new IllegalStateException(
                    "Patient and account email addresses are inconsistent."
            );
        }

        if (normalizedEmail.equalsIgnoreCase(
                lockedPatient.getEmail())) {
            throw new IllegalArgumentException(
                    "The new email address is already your current email."
            );
        }

        if (userAccountRepository.existsByEmail(normalizedEmail)
                || patientRepository.existsByEmailIgnoreCase(
                normalizedEmail)) {
            throw new IllegalArgumentException(
                    "This email address is already registered."
            );
        }

        boolean pendingEmailExists =
                patientRepository.existsByPendingEmailIgnoreCase(
                        normalizedEmail
                );

        boolean samePatientAlreadyRequested =
                normalizedEmail.equalsIgnoreCase(
                        lockedPatient.getPendingEmail()
                );

        if (pendingEmailExists && !samePatientAlreadyRequested) {
            throw new IllegalArgumentException(
                    "This email address is already pending verification."
            );
        }

        lockedPatient.setPendingEmail(normalizedEmail);
        patientRepository.save(lockedPatient);

        GeneratedAccountToken generatedToken =
                accountTokenService.generateForAccount(
                        account,
                        AccountTokenType.EMAIL_CHANGE
                );

        eventPublisher.publishEvent(
                new EmailChangeEvent(
                        account.getUserAccountId(),
                        normalizedEmail,
                        generatedToken.rawToken(),
                        generatedToken.expiresAt()
                )
        );
    }

    public void verifyEmailChange(String rawToken) {

        AccountToken token = accountTokenService.consumeToken(
                rawToken,
                AccountTokenType.EMAIL_CHANGE
        );

        UserAccount account = token.getUserAccount();

        if (account == null || token.getPatient() != null) {
            throw new IllegalArgumentException(
                    "Invalid email-change verification token."
            );
        }

        if (account.getRole() != UserRole.PATIENT) {
            throw new IllegalArgumentException(
                    "This token is not valid for a patient account."
            );
        }

        if (!account.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive accounts cannot change their email."
            );
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(
                        account.getUserAccountId()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Linked patient profile not found."
                ));

        Patient lockedPatient = patientRepository
                .findByIdForUpdate(patient.getPatientId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Linked patient profile not found."
                ));

        if (lockedPatient.getUserAccount() == null
                || !lockedPatient.getUserAccount()
                .getUserAccountId()
                .equals(account.getUserAccountId())) {
            throw new IllegalStateException(
                    "Patient and account relationship is inconsistent."
            );
        }

        if (!lockedPatient.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive patient profiles cannot change their email."
            );
        }

        String pendingEmail = lockedPatient.getPendingEmail();

        if (pendingEmail == null || pendingEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "There is no pending email change for this account."
            );
        }

        String normalizedEmail = pendingEmail.trim()
                .toLowerCase(Locale.ROOT);

        validateEmail(normalizedEmail);

        if (!account.getEmail().equalsIgnoreCase(
                lockedPatient.getEmail())) {
            throw new IllegalStateException(
                    "Patient and account email addresses are inconsistent."
            );
        }

        if (normalizedEmail.equalsIgnoreCase(
                lockedPatient.getEmail())) {
            throw new IllegalArgumentException(
                    "The pending email is already the current email."
            );
        }

        if (userAccountRepository.existsByEmail(normalizedEmail)
                || patientRepository.existsByEmailIgnoreCase(
                normalizedEmail)) {
            throw new IllegalArgumentException(
                    "This email address is no longer available."
            );
        }

        lockedPatient.setEmail(normalizedEmail);
        lockedPatient.setPendingEmail(null);
        lockedPatient.setEmailVerifiedAt(LocalDateTime.now());

        account.setEmail(normalizedEmail);

        patientRepository.save(lockedPatient);
        userAccountRepository.save(account);
    }

    private void validateEmail(String email) {
        if (email.length() > 254
                || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "Please provide a valid email address."
            );
        }
    }
}
