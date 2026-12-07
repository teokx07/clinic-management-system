
package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.AppointmentBookedEvent;
import com.clinic.management.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AppointmentBookedEventListener {

    private final EmailService emailService;

    public AppointmentBookedEventListener(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAppointmentBooked(
            AppointmentBookedEvent event
    ) {
        emailService.sendAppointmentBookedEmail(
                event.recipientEmail(),
                event.patientName(),
                event.doctorName(),
                event.branchName(),
                event.appointmentDate(),
                event.startTime(),
                event.endTime(),
                event.visitType()
        );
    }
}
