
package com.clinic.management.account.service;

import com.clinic.management.account.dto.GeneratedAccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class PasswordResetRequestService {

    private final UserAccountRepository userAccountRepository;
    private final AccountTokenService accountTokenService;
    private final ApplicationEventPublisher eventPublisher;

    public PasswordResetRequestService(
            UserAccountRepository userAccountRepository,
            AccountTokenService accountTokenService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userAccountRepository = userAccountRepository;
        this.accountTokenService = accountTokenService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void requestPasswordReset(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        UserAccount existingAccount = userAccountRepository
                .findByEmail(normalizedEmail)
                .orElse(null);

        if (existingAccount == null) {
            return;
        }

        UserAccount account = userAccountRepository
                .findByIdForUpdate(
                        existingAccount.getUserAccountId()
                )
                .orElse(null);

        // Recheck account state after acquiring the database lock.
        if (account == null
                || !account.isActive()
                || account.getEmail() == null
                || !account.getEmail().equalsIgnoreCase(normalizedEmail)) {
            return;
        }

        GeneratedAccountToken generatedToken =
                accountTokenService.generateForAccount(
                        account,
                        AccountTokenType.PASSWORD_RESET
                );

        eventPublisher.publishEvent(
                new PasswordResetEvent(
                        account.getUserAccountId(),
                        normalizedEmail,
                        generatedToken.rawToken(),
                        generatedToken.expiresAt()
                )
        );
    }
}
