
package com.clinic.management.account.service;

import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.common.enums.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordResetService {

    private final AccountTokenService accountTokenService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordResetService(
            AccountTokenService accountTokenService,
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.accountTokenService = accountTokenService;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserRole resetPassword(
            String rawToken,
            String newPassword
    ) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Password reset token is required."
            );
        }

        validatePassword(newPassword);

        AccountToken token = accountTokenService.consumeToken(
                rawToken,
                AccountTokenType.PASSWORD_RESET
        );

        if (token.getUserAccount() == null
                || token.getPatient() != null) {
            throw new IllegalArgumentException(
                    "Invalid password reset token."
            );
        }

        Long accountId = token.getUserAccount().getUserAccountId();

        UserAccount account = userAccountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User account was not found."
                ));

        if (!account.isActive()) {
            throw new IllegalStateException(
                    "This account cannot reset its password."
            );
        }

        account.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);

        userAccountRepository.save(account);

        accountTokenService.invalidateAccountTokens(
                account,
                AccountTokenType.PASSWORD_RESET
        );

        return account.getRole();
    }

    private void validatePassword(String password) {

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "New password is required."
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
