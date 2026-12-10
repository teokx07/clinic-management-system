
package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.PrescriptionCreatedEvent;
import com.clinic.management.notification.service.EmailRetryService;
import com.clinic.management.notification.service.EmailService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PrescriptionCreatedEventListener {

    private final EmailService emailService;
    private final EmailRetryService emailRetryService;

    public PrescriptionCreatedEventListener(
            EmailService emailService,
            EmailRetryService emailRetryService
    ) {
        this.emailService = emailService;
        this.emailRetryService = emailRetryService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePrescriptionCreated(PrescriptionCreatedEvent event) {
        emailRetryService.execute(() ->
                emailService.sendPrescriptionCreatedEmail(
                        event.recipientEmail(),
                        event.patientName(),
                        event.doctorName(),
                        event.branchName(),
                        event.prescriptionDate(),
                        event.versionNumber()
                )
        );
    }
}
