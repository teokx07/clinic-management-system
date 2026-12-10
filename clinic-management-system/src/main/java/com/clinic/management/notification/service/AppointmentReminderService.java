
package com.clinic.management.notification.service;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.appointment.service.AppointmentDurations;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.notification.event.AppointmentReminderEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class AppointmentReminderService {

    private static final int REMINDER_HOURS_BEFORE = 24;

    private final AppointmentRepository appointmentRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AppointmentReminderService(
            AppointmentRepository appointmentRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void sendDueAppointmentReminders() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.plusHours(REMINDER_HOURS_BEFORE);

        var appointments =
                appointmentRepository.findAppointmentsDueForReminder(
                        AppointmentStatus.CONFIRMED,
                        cutoff.toLocalDate(),
                        cutoff.toLocalTime(),
                        now.toLocalDate(),
                        now.toLocalTime()
                );

        for (Appointment appointment : appointments) {

            int duration = switch (appointment.getVisitType()) {
                case STANDARD -> AppointmentDurations.STANDARD_DURATION_MINUTES;
                case LONG -> AppointmentDurations.LONG_DURATION_MINUTES;
            };

            LocalTime endTime = appointment.getStartTime().plusMinutes(duration);

            eventPublisher.publishEvent(
                    new AppointmentReminderEvent(
                            appointment.getAppointmentId(),
                            appointment.getPatient().getEmail(),
                            appointment.getPatient().getFullName(),
                            appointment.getDoctor().getFullName(),
                            appointment.getBranch().getBranchName(),
                            appointment.getAppointmentDate(),
                            appointment.getStartTime(),
                            endTime,
                            appointment.getVisitType().name()
                    )
            );
        }
    }
}
