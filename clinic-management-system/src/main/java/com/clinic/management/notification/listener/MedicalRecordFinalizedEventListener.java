package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.MedicalRecordFinalizedEvent;
import com.clinic.management.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class MedicalRecordFinalizedEventListener {

    private final EmailService emailService;

    public MedicalRecordFinalizedEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMedicalRecordFinalized(
            MedicalRecordFinalizedEvent event
    ) {
        emailService.sendMedicalRecordFinalizedEmail(
                event.recipientEmail(),
                event.patientName(),
                event.doctorName(),
                event.branchName(),
                event.finalizedAt(),
                event.versionNumber()
        );
    }
}