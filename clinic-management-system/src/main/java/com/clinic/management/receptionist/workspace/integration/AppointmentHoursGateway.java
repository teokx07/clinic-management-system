package com.clinic.management.receptionist.workspace.integration;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.receptionist.workspace.service.SlotChecker;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
public class AppointmentHoursGateway implements AppointmentGateway {

    private final AppointmentRepository appointmentRepository;

    public AppointmentHoursGateway(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectedAppointment> findAffectedByHoursChange(Long branchId, DayOfWeek day, LocalTime newOpening,
                                                               LocalTime newClosing, boolean closed) {
        return appointmentRepository.searchForReceptionist(
                        0, 0, 0, branchId, false, AppointmentStatus.CONFIRMED,
                        LocalDate.now(), LocalDate.of(2999, 12, 31))
                .stream()
                .filter(a -> a.getAppointmentDate().getDayOfWeek() == day)
                .filter(a -> closed || !fits(a, newOpening, newClosing))
                .map(a -> new AffectedAppointment(
                        a.getAppointmentId(),
                        a.getAppointmentDate(),
                        a.getStartTime(),
                        a.getPatient().getFullName(),
                        a.getDoctor().getFullName()))
                .toList();
    }

    private static boolean fits(Appointment a, LocalTime opening, LocalTime closing) {
        LocalTime end = SlotChecker.endTime(a.getStartTime(), a.getVisitType());
        return opening != null && closing != null
                && !a.getStartTime().isBefore(opening) && !end.isAfter(closing);
    }
}