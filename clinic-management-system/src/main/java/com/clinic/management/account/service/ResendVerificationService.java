
package com.clinic.management.account.service;

import com.clinic.management.account.dto.GeneratedAccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.AccountTokenRepository;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.common.enums.UserRole;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional
public class ResendVerificationService {

    private final UserAccountRepository userAccountRepository;
    private final AccountTokenRepository accountTokenRepository;
    private final AccountTokenService accountTokenService;
    private final ApplicationEventPublisher eventPublisher;

    public ResendVerificationService(
            UserAccountRepository userAccountRepository,
            AccountTokenRepository accountTokenRepository,
            AccountTokenService accountTokenService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userAccountRepository = userAccountRepository;
        this.accountTokenRepository = accountTokenRepository;
        this.accountTokenService = accountTokenService;
        this.eventPublisher = eventPublisher;
    }

    public void resendVerificationEmail(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        UserAccount existingAccount = userAccountRepository
                .findByEmail(normalizedEmail)
                .orElse(null);

        // Do not reveal whether an account exists.
        if (existingAccount == null) {
            return;
        }

        // Lock and retrieve the latest account state.
        UserAccount account = userAccountRepository
                .findByIdForUpdate(existingAccount.getUserAccountId())
                .orElse(null);

        if (account == null
                || account.getRole() != UserRole.PATIENT
                || account.isActive()
                || account.getEmail() == null
                || !account.getEmail().equalsIgnoreCase(normalizedEmail)) {
            return;
        }

        boolean recentlySent = accountTokenRepository
                .existsByUserAccountAndTokenTypeAndCreatedAtAfter(
                        account,
                        AccountTokenType.EMAIL_VERIFICATION,
                        LocalDateTime.now().minusSeconds(60)
                );

        if (recentlySent) {
            return;
        }

        GeneratedAccountToken generatedToken =
                accountTokenService.generateForAccount(
                        account,
                        AccountTokenType.EMAIL_VERIFICATION
                );

        eventPublisher.publishEvent(
                new PatientRegistrationEvent(
                        account.getUserAccountId(),
                        normalizedEmail,
                        generatedToken.rawToken(),
                        generatedToken.expiresAt()
                )
        );
    }
}
