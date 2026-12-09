package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.entity.BranchOperatingHours;
import com.clinic.management.branch.repository.BranchOperatingHoursRepository;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentVisitType;
import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.entity.DoctorSchedule;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.doctor.repository.DoctorScheduleRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.receptionist.workspace.repository.RescheduleRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SlotChecker {

    public static final int BLOCK_MINUTES = 15;

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final BranchRepository branchRepository;
    private final BranchOperatingHoursRepository hoursRepository;
    private final AppointmentRepository appointmentRepository;
    private final RescheduleRequestRepository rescheduleRepository;

    public SlotChecker(DoctorRepository doctorRepository,
                       DoctorScheduleRepository scheduleRepository,
                       BranchRepository branchRepository,
                       BranchOperatingHoursRepository hoursRepository,
                       AppointmentRepository appointmentRepository,
                       RescheduleRequestRepository rescheduleRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.branchRepository = branchRepository;
        this.hoursRepository = hoursRepository;
        this.appointmentRepository = appointmentRepository;
        this.rescheduleRepository = rescheduleRepository;
    }

    public static int blocks(AppointmentVisitType type) {
        return type == AppointmentVisitType.LONG ? 2 : 1;
    }

    public static LocalTime endTime(LocalTime start, AppointmentVisitType type) {
        return start.plusMinutes((long) blocks(type) * BLOCK_MINUTES);
    }

    @Transactional(readOnly = true)
    public void requireAvailable(Long doctorId, Long branchId, LocalDate date, LocalTime time,
                                 AppointmentVisitType visit, Long ignoreAppointmentId) {
        if (time.getMinute() % BLOCK_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new BusinessRuleException("Appointments start on a 15-minute block (for example 09:00, 09:15, 09:30).");
        }
        LocalTime end = endTime(time, visit);
        if (!end.isAfter(time)) {
            throw new BusinessRuleException("The visit would run past midnight.");
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessRuleException("The selected doctor does not exist."));
        if (!doctor.isActive()) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " is inactive and cannot take appointments.");
        }
        if (!doctor.getBranch().getBranchId().equals(branchId)) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " does not work at the selected branch.");
        }
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new BusinessRuleException("The selected branch does not exist."));
        if (!branch.isActive()) {
            throw new BusinessRuleException("The selected branch is inactive.");
        }

        ClinicDayOfWeek clinicDay = ClinicDayOfWeek.valueOf(date.getDayOfWeek().name());
        BranchOperatingHours hours = hoursRepository.findByBranchAndDayOfWeek(branch, clinicDay).orElse(null);
        if (hours == null || hours.isClosed() || hours.getOpeningTime() == null || hours.getClosingTime() == null) {
            throw new BusinessRuleException("The branch is closed on " + date.getDayOfWeek() + ".");
        }
        if (time.isBefore(hours.getOpeningTime()) || end.isAfter(hours.getClosingTime())) {
            throw new BusinessRuleException("The visit (" + time + " - " + end + ") is outside the branch hours ("
                    + hours.getOpeningTime() + " - " + hours.getClosingTime() + ").");
        }

        List<DoctorSchedule> schedules = scheduleRepository
                .findAllByDoctorDoctorIdAndDayOfWeekAndActiveTrue(doctorId, clinicDay);
        boolean inSchedule = schedules.stream().anyMatch(s ->
                !date.isBefore(s.getEffectiveFrom())
                        && (s.getEffectiveUntil() == null || !date.isAfter(s.getEffectiveUntil()))
                        && !time.isBefore(s.getStartTime())
                        && !end.isAfter(s.getEndTime()));
        if (!inSchedule) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " is not available at " + time + " - " + end
                    + " on " + date + " (outside the doctor's working schedule).");
        }

        List<Appointment> blockers = appointmentRepository.findAllByDoctorAndAppointmentDateAndStatusIn(
                doctor, date, List.of(AppointmentStatus.CONFIRMED));
        for (Appointment a : blockers) {
            if (a.getAppointmentId().equals(ignoreAppointmentId)) {
                continue;
            }
            if (overlaps(time, end, a.getStartTime(), endTime(a.getStartTime(), a.getVisitType()))) {
                throw new BusinessRuleException("The doctor already has an appointment (#" + a.getAppointmentId()
                        + ") at " + a.getStartTime() + " that overlaps this time.");
            }
        }

        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(RescheduleService.RESERVATION_MINUTES);
        List<RescheduleRequest> reservations =
                rescheduleRepository.findActiveReservations(RescheduleStatus.PENDING, cutoff, date);
        for (RescheduleRequest r : reservations) {
            if (r.getAppointmentId().equals(ignoreAppointmentId)) {
                continue;
            }
            Appointment original = appointmentRepository.findById(r.getAppointmentId()).orElse(null);
            if (original != null && original.getDoctor().getDoctorId().equals(doctorId)
                    && overlaps(time, end, r.getRequestedStartTime(), r.getRequestedEndTime())) {
                throw new BusinessRuleException("This time is temporarily reserved for a pending reschedule request (#"
                        + r.getRequestId() + ").");
            }
        }
    }

    @Transactional(readOnly = true)
    public List<LocalTime> freeStarts(Long doctorId, Long branchId, LocalDate date, AppointmentVisitType visit) {
        List<LocalTime> free = new ArrayList<>();
        Branch branch = branchRepository.findById(branchId).orElse(null);
        if (branch == null) {
            return free;
        }
        ClinicDayOfWeek clinicDay = ClinicDayOfWeek.valueOf(date.getDayOfWeek().name());
        BranchOperatingHours hours = hoursRepository.findByBranchAndDayOfWeek(branch, clinicDay).orElse(null);
        if (hours == null || hours.isClosed() || hours.getOpeningTime() == null || hours.getClosingTime() == null) {
            return free;
        }
        LocalTime t = hours.getOpeningTime();
        t = t.withMinute((t.getMinute() / BLOCK_MINUTES) * BLOCK_MINUTES).withSecond(0).withNano(0);
        while (!endTime(t, visit).isAfter(hours.getClosingTime()) && endTime(t, visit).isAfter(t)) {
            if (!t.isBefore(hours.getOpeningTime())) {
                try {
                    requireAvailable(doctorId, branchId, date, t, visit, null);
                    if (!(date.equals(LocalDate.now()) && t.isBefore(currentBlockStart()))) {
                        free.add(t);
                    }
                } catch (BusinessRuleException ignored) {
                }
            }
            t = t.plusMinutes(BLOCK_MINUTES);
        }
        return free;
    }

    public static LocalTime currentBlockStart() {
        LocalTime n = LocalTime.now();
        return n.withMinute((n.getMinute() / BLOCK_MINUTES) * BLOCK_MINUTES).withSecond(0).withNano(0);
    }

    private static boolean overlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }
}