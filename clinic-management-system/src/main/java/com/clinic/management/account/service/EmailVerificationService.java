
package com.clinic.management.account.service;

import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional
public class EmailVerificationService {

    private final AccountTokenService accountTokenService;
    private final UserAccountRepository userAccountRepository;
    private final PatientRepository patientRepository;

    public EmailVerificationService(
            AccountTokenService accountTokenService,
            UserAccountRepository userAccountRepository,
            PatientRepository patientRepository
    ) {
        this.accountTokenService = accountTokenService;
        this.userAccountRepository = userAccountRepository;
        this.patientRepository = patientRepository;
    }

    public void verifyPatientEmail(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Verification token is required."
            );
        }

        // Consume the token within the current transaction.
        AccountToken token = accountTokenService.consumeToken(
                rawToken,
                AccountTokenType.EMAIL_VERIFICATION
        );

        UserAccount account = token.getUserAccount();

        if (account == null || token.getPatient() != null) {
            throw new IllegalArgumentException(
                    "This verification link is invalid."
            );
        }

        if (account.getRole() != UserRole.PATIENT) {
            throw new IllegalArgumentException(
                    "This verification link is invalid."
            );
        }

        if (account.isActive()) {
            throw new IllegalArgumentException(
                    "This account has already been verified."
            );
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(
                        account.getUserAccountId()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "The patient profile associated with this account could not be found."
                ));

        String accountEmail = account.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String patientEmail = patient.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!accountEmail.equals(patientEmail)) {
            throw new IllegalArgumentException(
                    "The account email does not match the patient profile."
            );
        }

        account.setActive(true);
        patient.setEmailVerifiedAt(LocalDateTime.now());

        userAccountRepository.save(account);
        patientRepository.save(patient);
    }
}
