package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.PrescriptionCreatedEvent;
import com.clinic.management.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PrescriptionCreatedEventListener {

    private final EmailService emailService;

    public PrescriptionCreatedEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePrescriptionCreated(PrescriptionCreatedEvent event) {
        emailService.sendPrescriptionCreatedEmail(
                event.recipientEmail(),
                event.patientName(),
                event.doctorName(),
                event.branchName(),
                event.prescriptionDate(),
                event.versionNumber()
        );
    }
}