
package com.clinic.management.account.service;

import com.clinic.management.notification.service.EmailRetryService;
import com.clinic.management.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PatientAccountLinkingEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(PatientAccountLinkingEventListener.class);

    private final EmailService emailService;
    private final EmailRetryService emailRetryService;

    public PatientAccountLinkingEventListener(
            EmailService emailService,
            EmailRetryService emailRetryService
    ) {
        this.emailService = emailService;
        this.emailRetryService = emailRetryService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePatientAccountLinking(
            PatientAccountLinkingEvent event
    ) {
        try {
            emailRetryService.execute(() ->
                    emailService.sendPatientAccountLinkingEmail(
                            event.email(),
                            event.rawToken(),
                            event.expiresAt()
                    )
            );
        } catch (Exception exception) {
            logger.error(
                    "Failed to send patient account-linking email.",
                    exception
            );
        }
    }
}
