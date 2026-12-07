
package com.clinic.management.account.service;

import com.clinic.management.notification.service.EmailRetryService;
import com.clinic.management.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordResetEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetEventListener.class);

    private final EmailService emailService;
    private final EmailRetryService emailRetryService;

    public PasswordResetEventListener(
            EmailService emailService,
            EmailRetryService emailRetryService
    ) {
        this.emailService = emailService;
        this.emailRetryService = emailRetryService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePasswordReset(PasswordResetEvent event) {

        try {
            emailRetryService.execute(() ->
                    emailService.sendPasswordResetEmail(
                            event.email(),
                            event.rawToken(),
                            event.expiresAt()
                    )
            );

        } catch (Exception exception) {
            logger.error(
                    "Failed to send password reset email for account ID {}.",
                    event.userAccountId(),
                    exception
            );
        }
    }
}
