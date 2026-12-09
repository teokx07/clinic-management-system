package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * One place that answers "can this doctor take a visit of this length at this date and time?".
 * Rules (report module 6): 15-minute blocks, doctor active and works at the branch, branch open,
 * inside the doctor's active schedule, no overlap with CONFIRMED appointments, PENDING appointments
 * that still hold their 30-minute reservation, or pending reschedule requests that still hold theirs.
 */
@Service
public class SlotChecker {

    public static final int BLOCK_MINUTES = 15;

    private final RcptDoctorRepository doctorRepository;
    private final RcptDoctorScheduleRepository scheduleRepository;
    private final ClinicBranchRepository branchRepository;
    private final RcptBranchOperatingHoursRepository hoursRepository;
    private final RcptAppointmentRepository appointmentRepository;
    private final RescheduleRequestRepository rescheduleRepository;

    public SlotChecker(RcptDoctorRepository doctorRepository, RcptDoctorScheduleRepository scheduleRepository,
                       ClinicBranchRepository branchRepository, RcptBranchOperatingHoursRepository hoursRepository,
                       RcptAppointmentRepository appointmentRepository, RescheduleRequestRepository rescheduleRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.branchRepository = branchRepository;
        this.hoursRepository = hoursRepository;
        this.appointmentRepository = appointmentRepository;
        this.rescheduleRepository = rescheduleRepository;
    }

    public static int blocks(VisitType type) {
        return type == VisitType.LONG ? 2 : 1;
    }

    public static LocalTime endTime(LocalTime start, VisitType type) {
        return start.plusMinutes((long) blocks(type) * BLOCK_MINUTES);
    }

    /** Throws BusinessRuleException (with the reason) when the slot cannot be used. */
    @Transactional(readOnly = true)
    public void requireAvailable(Long doctorId, Long branchId, LocalDate date, LocalTime time, VisitType visit,
                                 Long ignoreAppointmentId) {
        if (time.getMinute() % BLOCK_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new BusinessRuleException("Appointments start on a 15-minute block (for example 09:00, 09:15, 09:30).");
        }
        LocalTime end = endTime(time, visit);
        if (!end.isAfter(time)) {
            throw new BusinessRuleException("The visit would run past midnight.");
        }

        RcptDoctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessRuleException("The selected doctor does not exist."));
        if (!doctor.isActive()) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " is inactive and cannot take appointments.");
        }
        if (!doctor.getBranchId().equals(branchId)) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " does not work at the selected branch.");
        }
        ClinicBranch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new BusinessRuleException("The selected branch does not exist."));
        if (!branch.isActive()) {
            throw new BusinessRuleException("The selected branch is inactive.");
        }

        RcptBranchOperatingHours hours = hoursRepository.findByBranchId(branchId).stream()
                .filter(h -> h.getDayOfWeek() == date.getDayOfWeek()).findFirst().orElse(null);
        if (hours == null || hours.isClosed() || hours.getOpeningTime() == null || hours.getClosingTime() == null) {
            throw new BusinessRuleException("The branch is closed on " + date.getDayOfWeek() + ".");
        }
        if (time.isBefore(hours.getOpeningTime()) || end.isAfter(hours.getClosingTime())) {
            throw new BusinessRuleException("The visit (" + time + " - " + end + ") is outside the branch hours ("
                    + hours.getOpeningTime() + " - " + hours.getClosingTime() + ").");
        }

        boolean inSchedule = scheduleRepository.findByDoctorIdAndDayOfWeekAndActiveTrue(doctorId, date.getDayOfWeek())
                .stream().anyMatch(s -> !date.isBefore(s.getEffectiveFrom())
                        && (s.getEffectiveUntil() == null || !date.isAfter(s.getEffectiveUntil()))
                        && !time.isBefore(s.getStartTime()) && !end.isAfter(s.getEndTime()));
        if (!inSchedule) {
            throw new BusinessRuleException("Dr. " + doctor.getFullName() + " is not available at " + time + " - " + end
                    + " on " + date + " (outside the doctor's working schedule).");
        }

        LocalDateTime now = LocalDateTime.now();
        List<RcptAppointment> blockers = appointmentRepository.findByDoctorIdAndAppointmentDateAndStatusIn(
                doctorId, date, Set.of(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING));
        for (RcptAppointment a : blockers) {
            if (a.getId().equals(ignoreAppointmentId)) {
                continue;
            }
            boolean holds = a.getStatus() == AppointmentStatus.CONFIRMED
                    || (a.getReservationExpiresAt() != null && a.getReservationExpiresAt().isAfter(now));
            if (holds && overlaps(time, end, a.getAppointmentTime(), endTime(a.getAppointmentTime(), a.getVisitType()))) {
                throw new BusinessRuleException("The doctor already has an appointment (#" + a.getId() + ") at "
                        + a.getAppointmentTime() + " that overlaps this time.");
            }
        }

        List<RescheduleRequest> reservations =
                rescheduleRepository.findActiveReservations(RescheduleStatus.PENDING, now, date);
        for (RescheduleRequest r : reservations) {
            if (r.getAppointmentId().equals(ignoreAppointmentId)) {
                continue;
            }
            RcptAppointment original = appointmentRepository.findById(r.getAppointmentId()).orElse(null);
            if (original != null && original.getDoctorId().equals(doctorId)
                    && overlaps(time, end, r.getProposedTime(), endTime(r.getProposedTime(), original.getVisitType()))) {
                throw new BusinessRuleException("This time is temporarily reserved for a pending reschedule request (#"
                        + r.getId() + ").");
            }
        }
    }

    /** Free start times of the day (every 15 minutes) for the doctor; empty when the doctor/branch is unavailable. */
    @Transactional(readOnly = true)
    public List<LocalTime> freeStarts(Long doctorId, Long branchId, LocalDate date, VisitType visit) {
        List<LocalTime> free = new ArrayList<>();
        RcptBranchOperatingHours hours = hoursRepository.findByBranchId(branchId).stream()
                .filter(h -> h.getDayOfWeek() == date.getDayOfWeek()).findFirst().orElse(null);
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
                    // not free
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
