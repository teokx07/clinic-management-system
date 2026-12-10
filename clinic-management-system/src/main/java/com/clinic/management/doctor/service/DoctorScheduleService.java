package com.clinic.management.doctor.service;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.service.AppointmentDurations;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.doctor.dto.DoctorScheduleRequest;
import com.clinic.management.doctor.dto.DoctorScheduleResponse;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.entity.DoctorSchedule;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.doctor.repository.DoctorScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class DoctorScheduleService {

    private final DoctorScheduleRepository doctorScheduleRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public DoctorScheduleService(
            DoctorScheduleRepository doctorScheduleRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository
    ) {
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public DoctorScheduleResponse createSchedule(DoctorScheduleRequest request) {
        validateRequest(request);

        Doctor doctor = findActiveDoctor(request.doctorId());

        validateNoOverlap(request, null);

        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setEffectiveFrom(request.effectiveFrom());
        schedule.setEffectiveUntil(request.effectiveUntil());
        schedule.setActive(true);

        return toResponse(doctorScheduleRepository.save(schedule));
    }

    @Transactional(readOnly = true)
    public DoctorScheduleResponse getScheduleById(Long scheduleId) {
        return toResponse(findSchedule(scheduleId));
    }

    @Transactional(readOnly = true)
    public List<DoctorScheduleResponse> getActiveSchedulesByDoctor(Long doctorId) {
        findActiveDoctor(doctorId);

        return doctorScheduleRepository
                .findAllByDoctorDoctorIdAndActiveTrue(doctorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DoctorScheduleResponse updateSchedule(
            Long scheduleId,
            DoctorScheduleRequest request
    ) {
        validateRequest(request);

        DoctorSchedule schedule = findSchedule(scheduleId);

        if (!schedule.isActive()) {
            throw new IllegalArgumentException(
                    "An inactive schedule cannot be updated."
            );
        }

        if (!schedule.getDoctor().getDoctorId().equals(request.doctorId())) {
            throw new IllegalArgumentException(
                    "A schedule cannot be reassigned to another doctor."
            );
        }

        validateNoOverlap(request, scheduleId);
        validateNoAppointmentConflicts(schedule, request);

        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setEffectiveFrom(request.effectiveFrom());
        schedule.setEffectiveUntil(request.effectiveUntil());

        return toResponse(doctorScheduleRepository.save(schedule));
    }

    public void deactivateSchedule(Long scheduleId) {
        DoctorSchedule schedule = findSchedule(scheduleId);

        if (!schedule.isActive()) {
            throw new IllegalArgumentException(
                    "This schedule is already inactive."
            );
        }

        validateNoAppointmentConflicts(schedule, null);
        schedule.setActive(false);
        doctorScheduleRepository.save(schedule);
    }

    public void reactivateSchedule(Long scheduleId) {
        DoctorSchedule schedule = findSchedule(scheduleId);

        if (schedule.isActive()) {
            throw new IllegalArgumentException(
                    "This schedule is already active."
            );
        }

        Doctor doctor = findActiveDoctor(
                schedule.getDoctor().getDoctorId()
        );

        DoctorScheduleRequest request = new DoctorScheduleRequest(
                doctor.getDoctorId(),
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getEffectiveFrom(),
                schedule.getEffectiveUntil()
        );

        validateRequest(request);
        validateNoOverlap(request, scheduleId);

        schedule.setActive(true);
        doctorScheduleRepository.save(schedule);
    }

    // ==================== DOCTOR SELF-SERVICE ====================

    @Transactional(readOnly = true)
    public List<DoctorScheduleResponse> getMySchedules(Long doctorId) {
        findActiveDoctor(doctorId);

        return doctorScheduleRepository
                .findAllByDoctorDoctorId(doctorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DoctorScheduleResponse createMySchedule(
            Long doctorId,
            DoctorScheduleRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Schedule information is required."
            );
        }

        DoctorScheduleRequest securedRequest = new DoctorScheduleRequest(
                doctorId,
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                request.effectiveFrom(),
                request.effectiveUntil()
        );

        return createSchedule(securedRequest);
    }

    public DoctorScheduleResponse updateMySchedule(
            Long doctorId,
            Long scheduleId,
            DoctorScheduleRequest request
    ) {
        DoctorSchedule schedule = findOwnedSchedule(doctorId, scheduleId);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Schedule information is required."
            );
        }

        DoctorScheduleRequest securedRequest = new DoctorScheduleRequest(
                doctorId,
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                request.effectiveFrom(),
                request.effectiveUntil()
        );

        return updateSchedule(
                schedule.getDoctorScheduleId(),
                securedRequest
        );
    }

    public void deactivateMySchedule(Long doctorId, Long scheduleId) {
        findOwnedSchedule(doctorId, scheduleId);
        deactivateSchedule(scheduleId);
    }

    public void reactivateMySchedule(Long doctorId, Long scheduleId) {
        findOwnedSchedule(doctorId, scheduleId);
        reactivateSchedule(scheduleId);
    }

    // ==================== APPOINTMENT CONFLICT VALIDATION ====================
    private void validateNoAppointmentConflicts(
            DoctorSchedule schedule,
            DoctorScheduleRequest replacementRequest
    ) {
        LocalDate fromDate = schedule.getEffectiveFrom();

        // MySQL DATE supports dates up to 9999-12-31.
        LocalDate toDate = schedule.getEffectiveUntil() != null
                ? schedule.getEffectiveUntil()
                : LocalDate.of(9999, 12, 31);

        List<Appointment> appointments =
                appointmentRepository
                        .findAllByDoctorAndAppointmentDateBetweenAndStatusOrderByAppointmentDateAscStartTimeAsc(
                                schedule.getDoctor(),
                                fromDate,
                                toDate,
                                AppointmentStatus.CONFIRMED
                        );

        List<DoctorSchedule> otherSchedules =
                doctorScheduleRepository
                        .findAllByDoctorDoctorIdAndActiveTrue(
                                schedule.getDoctor().getDoctorId()
                        );

        LocalDateTime now = LocalDateTime.now();

        for (Appointment appointment : appointments) {

            LocalDateTime appointmentStart =
                    appointment.getAppointmentDate()
                            .atTime(appointment.getStartTime());

            if (!appointmentStart.isAfter(now)) {
                continue;
            }

            LocalTime appointmentEnd = appointment.getStartTime()
                    .plusMinutes(switch (appointment.getVisitType()) {
                        case STANDARD -> AppointmentDurations.STANDARD_DURATION_MINUTES;
                        case LONG -> AppointmentDurations.LONG_DURATION_MINUTES;
                    });

            boolean wasCovered = isWithinSchedule(
                    appointment,
                    schedule.getDayOfWeek(),
                    schedule.getStartTime(),
                    schedule.getEndTime(),
                    schedule.getEffectiveFrom(),
                    schedule.getEffectiveUntil(),
                    appointmentEnd
            );

            if (!wasCovered) {
                continue;
            }

            boolean stillCovered = replacementRequest != null
                    && isWithinSchedule(
                    appointment,
                    replacementRequest.dayOfWeek(),
                    replacementRequest.startTime(),
                    replacementRequest.endTime(),
                    replacementRequest.effectiveFrom(),
                    replacementRequest.effectiveUntil(),
                    appointmentEnd
            );

            if (!stillCovered) {
                for (DoctorSchedule other : otherSchedules) {

                    if (other.getDoctorScheduleId()
                            .equals(schedule.getDoctorScheduleId())) {
                        continue;
                    }

                    if (isWithinSchedule(
                            appointment,
                            other.getDayOfWeek(),
                            other.getStartTime(),
                            other.getEndTime(),
                            other.getEffectiveFrom(),
                            other.getEffectiveUntil(),
                            appointmentEnd
                    )) {
                        stillCovered = true;
                        break;
                    }
                }
            }

            if (!stillCovered) {
                throw new IllegalArgumentException(
                        "This schedule cannot be changed because it would leave an existing confirmed appointment outside your working hours."
                );
            }
        }
    }

    private boolean isWithinSchedule(
            Appointment appointment,
            ClinicDayOfWeek scheduleDay,
            LocalTime scheduleStart,
            LocalTime scheduleEnd,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil,
            LocalTime appointmentEnd
    ) {
        LocalDate appointmentDate = appointment.getAppointmentDate();

        boolean correctDay = appointmentDate.getDayOfWeek().name()
                .equals(scheduleDay.name());

        boolean withinEffectiveDates =
                !appointmentDate.isBefore(effectiveFrom)
                        && (effectiveUntil == null
                        || !appointmentDate.isAfter(effectiveUntil));

        boolean withinWorkingHours =
                !appointment.getStartTime().isBefore(scheduleStart)
                        && !appointmentEnd.isAfter(scheduleEnd);

        return correctDay && withinEffectiveDates && withinWorkingHours;
    }

    // ==================== OWNERSHIP VALIDATION ====================
    private DoctorSchedule findOwnedSchedule(
            Long doctorId,
            Long scheduleId
    ) {
        findActiveDoctor(doctorId);

        DoctorSchedule schedule = findSchedule(scheduleId);

        if (!schedule.getDoctor().getDoctorId().equals(doctorId)) {
            throw new IllegalArgumentException(
                    "You are not authorized to manage this schedule."
            );
        }

        return schedule;
    }

    private void validateRequest(DoctorScheduleRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Schedule information is required."
            );
        }

        if (request.doctorId() == null) {
            throw new IllegalArgumentException(
                    "Doctor ID is required."
            );
        }

        if (request.dayOfWeek() == null) {
            throw new IllegalArgumentException(
                    "Day of the week is required."
            );
        }

        if (request.startTime() == null || request.endTime() == null) {
            throw new IllegalArgumentException(
                    "Schedule start and end times are required."
            );
        }

        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException(
                    "Schedule end time must be later than start time."
            );
        }

        if (request.effectiveFrom() == null) {
            throw new IllegalArgumentException(
                    "Schedule effective start date is required."
            );
        }

        if (request.effectiveUntil() != null
                && request.effectiveUntil().isBefore(request.effectiveFrom())) {
            throw new IllegalArgumentException(
                    "Schedule effective end date cannot be before its start date."
            );
        }
    }

    private void validateNoOverlap(
            DoctorScheduleRequest request,
            Long excludedScheduleId
    ) {
        List<DoctorSchedule> existingSchedules =
                doctorScheduleRepository
                        .findAllByDoctorDoctorIdAndActiveTrue(request.doctorId());

        for (DoctorSchedule existing : existingSchedules) {

            if (excludedScheduleId != null
                    && existing.getDoctorScheduleId().equals(excludedScheduleId)) {
                continue;
            }

            if (existing.getDayOfWeek() != request.dayOfWeek()) {
                continue;
            }

            if (!effectivePeriodsOverlap(
                    request.effectiveFrom(),
                    request.effectiveUntil(),
                    existing.getEffectiveFrom(),
                    existing.getEffectiveUntil()
            )) {
                continue;
            }

            boolean timeOverlaps =
                    request.startTime().isBefore(existing.getEndTime())
                            && request.endTime().isAfter(existing.getStartTime());

            if (timeOverlaps) {
                throw new IllegalArgumentException(
                        "This schedule overlaps with another active schedule."
                );
            }
        }
    }

    private boolean effectivePeriodsOverlap(
            LocalDate newStart,
            LocalDate newEnd,
            LocalDate existingStart,
            LocalDate existingEnd
    ) {
        boolean newEndsAfterExistingStarts =
                newEnd == null || !newEnd.isBefore(existingStart);

        boolean existingEndsAfterNewStarts =
                existingEnd == null || !existingEnd.isBefore(newStart);

        return newEndsAfterExistingStarts && existingEndsAfterNewStarts;
    }

    private Doctor findActiveDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Doctor not found."
                ));

        if (!doctor.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot manage schedules for an inactive doctor."
            );
        }

        return doctor;
    }

    private DoctorSchedule findSchedule(Long scheduleId) {
        return doctorScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Doctor schedule not found."
                ));
    }

    private DoctorScheduleResponse toResponse(DoctorSchedule schedule) {
        return new DoctorScheduleResponse(
                schedule.getDoctorScheduleId(),
                schedule.getDoctor().getDoctorId(),
                schedule.getDoctor().getFullName(),
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getEffectiveFrom(),
                schedule.getEffectiveUntil(),
                schedule.isActive()
        );
    }
}