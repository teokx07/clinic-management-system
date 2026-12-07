
package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.AppointmentRescheduledEvent;
import com.clinic.management.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AppointmentRescheduledEventListener {

    private final EmailService emailService;

    public AppointmentRescheduledEventListener(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAppointmentRescheduled(
            AppointmentRescheduledEvent event
    ) {
        emailService.sendAppointmentRescheduledEmail(
                event.recipientEmail(),
                event.patientName(),
                event.doctorName(),
                event.branchName(),
                event.oldAppointmentDate(),
                event.oldStartTime(),
                event.oldEndTime(),
                event.newAppointmentDate(),
                event.newStartTime(),
                event.newEndTime(),
                event.visitType()
        );
    }
}
