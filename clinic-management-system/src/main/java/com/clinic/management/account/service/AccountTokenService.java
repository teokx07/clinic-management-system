
package com.clinic.management.account.service;

import com.clinic.management.account.dto.GeneratedAccountToken;
import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.AccountTokenRepository;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@Transactional
public class AccountTokenService {

    private final AccountTokenRepository accountTokenRepository;
    private final UserAccountRepository userAccountRepository;
    private final PatientRepository patientRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${clinic.security.email-verification-token-minutes:30}")
    private long emailVerificationMinutes;

    @Value("${clinic.security.password-reset-token-minutes:15}")
    private long passwordResetMinutes;

    @Value("${clinic.security.email-change-token-minutes:30}")
    private long emailChangeMinutes;

    public AccountTokenService(
            AccountTokenRepository accountTokenRepository,
            UserAccountRepository userAccountRepository,
            PatientRepository patientRepository
    ) {
        this.accountTokenRepository = accountTokenRepository;
        this.userAccountRepository = userAccountRepository;
        this.patientRepository = patientRepository;
    }

    public GeneratedAccountToken generateForAccount(
            UserAccount account,
            AccountTokenType tokenType
    ) {
        validateAccountTokenType(tokenType);

        if (account == null || account.getUserAccountId() == null) {
            throw new IllegalArgumentException(
                    "A persisted user account is required."
            );
        }

        UserAccount lockedAccount = userAccountRepository
                .findByIdForUpdate(account.getUserAccountId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User account was not found."
                ));

        invalidateAccountTokens(lockedAccount, tokenType);

        return createToken(
                lockedAccount,
                null,
                tokenType,
                getExpiryMinutes(tokenType)
        );
    }

    public GeneratedAccountToken generateForPatient(
            Patient patient,
            AccountTokenType tokenType
    ) {
        if (patient == null || patient.getPatientId() == null) {
            throw new IllegalArgumentException(
                    "A persisted patient record is required."
            );
        }

        if (tokenType != AccountTokenType.EMAIL_VERIFICATION) {
            throw new IllegalArgumentException(
                    "Patient-targeted tokens only support email verification."
            );
        }

        Patient lockedPatient = patientRepository
                .findByIdForUpdate(patient.getPatientId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Patient record was not found."
                ));

        if (lockedPatient.getUserAccount() != null) {
            throw new IllegalArgumentException(
                    "This patient already has a linked online account."
            );
        }

        invalidatePatientTokens(lockedPatient, tokenType);

        return createToken(
                null,
                lockedPatient,
                tokenType,
                getExpiryMinutes(tokenType)
        );
    }

    @Transactional(readOnly = true)
    public AccountToken validateToken(
            String rawToken,
            AccountTokenType expectedType
    ) {
        validateRawToken(rawToken);

        if (expectedType == null) {
            throw new IllegalArgumentException(
                    "Token type is required."
            );
        }

        String tokenHash = hashToken(rawToken);

        AccountToken token = accountTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired token."
                ));

        if (token.getUsedAt() != null) {
            throw new IllegalArgumentException(
                    "This token has already been used."
            );
        }

        if (!token.getTokenType().equals(expectedType)) {
            throw new IllegalArgumentException(
                    "Invalid token type."
            );
        }

        if (!token.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "This token has expired."
            );
        }

        validateTokenTarget(token);

        return token;
    }

    public AccountToken consumeToken(
            String rawToken,
            AccountTokenType expectedType
    ) {
        validateRawToken(rawToken);

        if (expectedType == null) {
            throw new IllegalArgumentException(
                    "Token type is required."
            );
        }

        String tokenHash = hashToken(rawToken);

        AccountToken token = accountTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired token."
                ));

        if (token.getUsedAt() != null) {
            throw new IllegalArgumentException(
                    "This token has already been used."
            );
        }

        if (!token.getTokenType().equals(expectedType)) {
            throw new IllegalArgumentException(
                    "Invalid token type."
            );
        }

        if (!token.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "This token has expired."
            );
        }

        validateTokenTarget(token);

        token.setUsedAt(LocalDateTime.now());

        return accountTokenRepository.save(token);
    }

    public void invalidateAccountTokens(
            UserAccount account,
            AccountTokenType tokenType
    ) {
        List<AccountToken> tokens = accountTokenRepository
                .findAllByUserAccountAndTokenTypeAndUsedAtIsNull(
                        account,
                        tokenType
                );

        markTokensUsed(tokens);
    }

    public void invalidatePatientTokens(
            Patient patient,
            AccountTokenType tokenType
    ) {
        List<AccountToken> tokens = accountTokenRepository
                .findAllByPatientAndTokenTypeAndUsedAtIsNull(
                        patient,
                        tokenType
                );

        markTokensUsed(tokens);
    }

    private GeneratedAccountToken createToken(
            UserAccount account,
            Patient patient,
            AccountTokenType tokenType,
            long expiryMinutes
    ) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        LocalDateTime expiresAt =
                LocalDateTime.now().plusMinutes(expiryMinutes);

        AccountToken token = new AccountToken();

        token.setUserAccount(account);
        token.setPatient(patient);
        token.setTokenHash(hashToken(rawToken));
        token.setTokenType(tokenType);
        token.setExpiresAt(expiresAt);
        token.setUsedAt(null);

        accountTokenRepository.save(token);

        return new GeneratedAccountToken(
                rawToken,
                tokenType,
                expiresAt
        );
    }

    private void markTokensUsed(List<AccountToken> tokens) {
        if (tokens.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        for (AccountToken token : tokens) {
            token.setUsedAt(now);
        }

        accountTokenRepository.saveAll(tokens);
    }

    private void validateTokenTarget(AccountToken token) {
        boolean hasAccount = token.getUserAccount() != null;
        boolean hasPatient = token.getPatient() != null;

        if (hasAccount == hasPatient) {
            throw new IllegalStateException(
                    "Token must belong to exactly one target."
            );
        }
    }

    private void validateAccountTokenType(
            AccountTokenType tokenType
    ) {
        if (tokenType == null) {
            throw new IllegalArgumentException(
                    "Token type is required."
            );
        }

        if (tokenType == AccountTokenType.EMAIL_VERIFICATION
                || tokenType == AccountTokenType.PASSWORD_RESET
                || tokenType == AccountTokenType.EMAIL_CHANGE) {
            return;
        }

        throw new IllegalArgumentException(
                "Unsupported account token type."
        );
    }

    private void validateRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Verification token is required."
            );
        }
    }

    private long getExpiryMinutes(AccountTokenType tokenType) {
        long expiryMinutes = switch (tokenType) {
            case EMAIL_VERIFICATION -> emailVerificationMinutes;
            case PASSWORD_RESET -> passwordResetMinutes;
            case EMAIL_CHANGE -> emailChangeMinutes;
        };

        if (expiryMinutes <= 0) {
            throw new IllegalStateException(
                    "Token expiry configuration must be greater than zero."
            );
        }

        return expiryMinutes;
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available.",
                    exception
            );
        }
    }
}
