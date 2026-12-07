
package com.clinic.management.notification.listener;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.notification.event.AppointmentReminderEvent;
import com.clinic.management.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

@Component
public class AppointmentReminderEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(AppointmentReminderEventListener.class);

    private final EmailService emailService;
    private final AppointmentRepository appointmentRepository;

    public AppointmentReminderEventListener(
            EmailService emailService,
            AppointmentRepository appointmentRepository
    ) {
        this.emailService = emailService;
        this.appointmentRepository = appointmentRepository;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    @Transactional
    public void handleAppointmentReminder(
            AppointmentReminderEvent event
    ) {

        try {
            Appointment appointment = appointmentRepository
                    .findById(event.appointmentId())
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Appointment not found: "
                                            + event.appointmentId()
                            )
                    );

            // Avoid sending a reminder that was already delivered.
            if (appointment.getReminderSentAt() != null) {
                return;
            }

            emailService.sendAppointmentReminderEmail(
                    event.recipientEmail(),
                    event.patientName(),
                    event.doctorName(),
                    event.branchName(),
                    event.appointmentDate(),
                    event.startTime(),
                    event.endTime(),
                    event.visitType()
            );

            // Mark as sent only after SMTP accepts the message.
            appointment.setReminderSentAt(LocalDateTime.now());

            appointmentRepository.save(appointment);

            logger.info(
                    "Appointment reminder successfully sent for appointment ID {}.",
                    event.appointmentId()
            );

        } catch (Exception exception) {

            logger.error(
                    "Failed to send appointment reminder for appointment ID {}. "
                            + "It will be retried by the scheduled task.",
                    event.appointmentId(),
                    exception
            );
        }
    }
}
