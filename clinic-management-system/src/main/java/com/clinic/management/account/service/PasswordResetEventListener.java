
package com.clinic.management.account.service;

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

    public PasswordResetEventListener(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePasswordReset(PasswordResetEvent event) {

        try {
            emailService.sendPasswordResetEmail(
                    event.email(),
                    event.rawToken(),
                    event.expiresAt()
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
