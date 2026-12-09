package com.clinic.management.receptionist.workspace.integration;

import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.entity.AppointmentStatus;
import com.clinic.management.receptionist.workspace.entity.RcptDoctor;
import com.clinic.management.receptionist.workspace.repository.RcptAppointmentRepository;
import com.clinic.management.receptionist.workspace.repository.RcptDoctorRepository;
import com.clinic.management.receptionist.workspace.service.SlotChecker;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * Real {@link AppointmentGateway}: upcoming PENDING / CONFIRMED appointments of the branch on that weekday
 * that would no longer fit inside the new operating hours.
 */
@Component
public class AppointmentHoursGateway implements AppointmentGateway {

    private final RcptAppointmentRepository appointmentRepository;
    private final RcptDoctorRepository doctorRepository;
    private final PatientDirectory patientDirectory;

    public AppointmentHoursGateway(RcptAppointmentRepository appointmentRepository, RcptDoctorRepository doctorRepository,
                                   PatientDirectory patientDirectory) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientDirectory = patientDirectory;
    }

    @Override
    public List<AffectedAppointment> findAffectedByHoursChange(Long branchId, DayOfWeek day, LocalTime newOpening,
                                                               LocalTime newClosing, boolean closed) {
        return appointmentRepository.findByBranchIdAndAppointmentDateGreaterThanEqualAndStatusIn(
                        branchId, LocalDate.now(), Set.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED))
                .stream()
                .filter(a -> a.getAppointmentDate().getDayOfWeek() == day)
                .filter(a -> closed || !fits(a, newOpening, newClosing))
                .map(a -> new AffectedAppointment(a.getId(), a.getAppointmentDate(), a.getAppointmentTime(),
                        patientDirectory.displayName(a.getPatientId()),
                        doctorRepository.findById(a.getDoctorId()).map(RcptDoctor::getFullName).orElse("-")))
                .toList();
    }

    private static boolean fits(RcptAppointment a, LocalTime opening, LocalTime closing) {
        LocalTime end = SlotChecker.endTime(a.getAppointmentTime(), a.getVisitType());
        return opening != null && closing != null
                && !a.getAppointmentTime().isBefore(opening) && !end.isAfter(closing);
    }
}
