
package com.clinic.management.account.service;

import com.clinic.management.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class EmailChangeEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailChangeEventListener.class);

    private final EmailService emailService;

    public EmailChangeEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEmailChange(EmailChangeEvent event) {

        try {
            emailService.sendEmailChangeVerificationEmail(
                    event.newEmail(),
                    event.rawToken(),
                    event.expiresAt()
            );

        } catch (Exception exception) {

            logger.error(
                    "Failed to send email-change verification for account ID {}.",
                    event.userAccountId(),
                    exception
            );
        }
    }
}
