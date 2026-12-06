
package com.clinic.management.account.service;

import com.clinic.management.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PatientRegistrationEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(PatientRegistrationEventListener.class);

    private final EmailService emailService;

    public PatientRegistrationEventListener(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePatientRegistration(
            PatientRegistrationEvent event
    ) {
        try {
            emailService.sendPatientVerificationEmail(
                    event.email(),
                    event.rawToken(),
                    event.expiresAt()
            );

        } catch (Exception exception) {
            logger.error(
                    "Failed to send patient verification email for account ID {}.",
                    event.userAccountId(),
                    exception
            );
        }
    }
}
