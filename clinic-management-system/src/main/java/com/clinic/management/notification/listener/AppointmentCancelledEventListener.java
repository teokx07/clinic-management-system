
package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.AppointmentCancelledEvent;
import com.clinic.management.notification.service.EmailRetryService;
import com.clinic.management.notification.service.EmailService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AppointmentCancelledEventListener {

    private final EmailService emailService;
    private final EmailRetryService emailRetryService;

    public AppointmentCancelledEventListener(
            EmailService emailService,
            EmailRetryService emailRetryService
    ) {
        this.emailService = emailService;
        this.emailRetryService = emailRetryService;
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAppointmentCancelled(
            AppointmentCancelledEvent event
    ) {
        emailRetryService.execute(() ->
                emailService.sendAppointmentCancelledEmail(
                        event.recipientEmail(),
                        event.patientName(),
                        event.doctorName(),
                        event.branchName(),
                        event.appointmentDate(),
                        event.startTime(),
                        event.endTime(),
                        event.visitType(),
                        event.cancellationReason()
                )
        );
    }
}
