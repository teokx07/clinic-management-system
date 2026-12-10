
package com.clinic.management.appointment.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.dto.AppointmentBookingRequest;
import com.clinic.management.appointment.dto.AppointmentCancellationRequest;
import com.clinic.management.appointment.dto.AppointmentHistoryResponse;
import com.clinic.management.appointment.dto.AppointmentRescheduleRequest;
import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.entity.AppointmentHistory;
import com.clinic.management.appointment.repository.AppointmentHistoryRepository;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.entity.BranchOperatingHours;
import com.clinic.management.branch.repository.BranchOperatingHoursRepository;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.common.enums.AppointmentHistoryAction;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentType;
import com.clinic.management.common.enums.AppointmentVisitType;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.entity.DoctorSchedule;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.doctor.repository.DoctorScheduleRepository;
import com.clinic.management.notification.event.AppointmentBookedEvent;
import com.clinic.management.notification.event.AppointmentCancelledEvent;
import com.clinic.management.notification.event.AppointmentRescheduledEvent;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional
public class AppointmentService {

    private static final int STANDARD_DURATION_MINUTES = 15;
    private static final int LONG_DURATION_MINUTES = 30;
    private static final int MINIMUM_BOOKING_LEAD_MINUTES = 10;
    private static final int APPOINTMENT_MODIFICATION_CUTOFF_HOURS = 24;

    private static final List<AppointmentStatus> DOCTOR_APPOINTMENT_STATUSES =
            List.of(
                    AppointmentStatus.CONFIRMED,
                    AppointmentStatus.AWAITING_TEST_RESULTS,
                    AppointmentStatus.EXPIRED
            );

    private final ApplicationEventPublisher eventPublisher;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentHistoryRepository appointmentHistoryRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final ReceptionistRepository receptionistRepository;
    private final BranchOperatingHoursRepository branchOperatingHoursRepository;
    private final OrderedTestRepository orderedTestRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            AppointmentHistoryRepository appointmentHistoryRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            DoctorScheduleRepository doctorScheduleRepository,
            ReceptionistRepository receptionistRepository,
            BranchOperatingHoursRepository branchOperatingHoursRepository,
            OrderedTestRepository orderedTestRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentHistoryRepository = appointmentHistoryRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.receptionistRepository = receptionistRepository;
        this.branchOperatingHoursRepository = branchOperatingHoursRepository;
        this.orderedTestRepository = orderedTestRepository;
        this.eventPublisher = eventPublisher;
    }

    // =========================================================
    // PATIENT BOOKING
    // =========================================================

    public AppointmentResponse bookAppointmentForPatient(
            AppointmentBookingRequest request,
            UserAccount actor
    ) {
        validateActorAccount(actor, UserRole.PATIENT);

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Patient::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Patient profile is linked to this account."
                        )
                );

        if (request.appointmentType() != AppointmentType.SCHEDULED) {
            throw new IllegalArgumentException(
                    "Patients can only book scheduled appointments."
            );
        }

        return createAppointment(patient, request, actor, null);
    }

    // =========================================================
    // RECEPTIONIST BOOKING
    // =========================================================

    public AppointmentResponse bookAppointmentForReceptionist(
            String patientEmail,
            AppointmentBookingRequest request,
            UserAccount actor
    ) {
        validateActorAccount(actor, UserRole.RECEPTIONIST);

        Receptionist receptionist = getActiveReceptionist(actor);

        if (patientEmail == null || patientEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Please select a patient."
            );
        }

        Patient patient = patientRepository
                .findByEmailIgnoreCase(patientEmail.trim())
                .filter(Patient::isActive)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Active Patient not found."
                        )
                );

        return createAppointment(
                patient,
                request,
                actor,
                receptionist
        );
    }

    private AppointmentResponse createAppointment(
            Patient patient,
            AppointmentBookingRequest request,
            UserAccount actor,
            Receptionist receptionist
    ) {
        validateBookingRequest(request);

        if (receptionist == null
                && request.appointmentType() != AppointmentType.SCHEDULED) {
            throw new IllegalArgumentException(
                    "Only Receptionists can create walk-in appointments."
            );
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(
                        request.doctorId()
                )
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Active Doctor not found."
                        )
                );

        if (doctor.getUserAccount() == null
                || !doctor.getUserAccount().isActive()
                || doctor.getUserAccount().getRole() != UserRole.DOCTOR) {
            throw new IllegalArgumentException(
                    "The Doctor account is inactive or invalid."
            );
        }

        Branch branch = doctor.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalArgumentException(
                    "The Doctor's assigned Branch is inactive."
            );
        }

        if (receptionist != null
                && !receptionist.getBranch().getBranchId()
                .equals(branch.getBranchId())) {
            throw new IllegalArgumentException(
                    "Receptionists can only book appointments "
                            + "for Doctors at their assigned Branch."
            );
        }

        LocalTime endTime = calculateEndTime(
                request.startTime(),
                request.visitType()
        );

        validateBookingLeadTime(
                request.appointmentDate(),
                request.startTime()
        );

        validateDoctorSchedule(
                doctor,
                request.appointmentDate(),
                request.startTime(),
                endTime
        );

        validateBranchOperatingHours(
                branch,
                request.appointmentDate(),
                request.startTime(),
                endTime
        );

        validateAvailability(
                doctor,
                request.appointmentDate(),
                request.startTime(),
                endTime,
                null
        );

        Appointment appointment = new Appointment();

        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setBranch(branch);
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(request.startTime());
        appointment.setVisitType(request.visitType());
        appointment.setAppointmentType(request.appointmentType());
        appointment.setReason(normalizeReason(request.reason()));
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setCreatedByAccount(actor);

        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        recordHistory(
                savedAppointment,
                AppointmentHistoryAction.BOOKED,
                null,
                savedAppointment.getVisitType(),
                null,
                null,
                savedAppointment.getAppointmentDate(),
                savedAppointment.getStartTime(),
                null,
                savedAppointment.getStatus(),
                request.reason(),
                actor
        );

        eventPublisher.publishEvent(
                new AppointmentBookedEvent(
                        patient.getEmail(),
                        patient.getFullName(),
                        doctor.getFullName(),
                        branch.getBranchName(),
                        savedAppointment.getAppointmentDate(),
                        savedAppointment.getStartTime(),
                        endTime,
                        savedAppointment.getVisitType().name()
                )
        );

        return toAppointmentResponse(savedAppointment);
    }

    // =========================================================
    // RESCHEDULING
    // =========================================================

    public AppointmentResponse rescheduleAppointment(
            Long appointmentId,
            AppointmentRescheduleRequest request,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        Appointment appointment = appointmentRepository.findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );

        validateAppointmentAccess(appointment, actor);

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Only confirmed appointments can be rescheduled."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime originalStart = appointment.getAppointmentDate()
                .atTime(appointment.getStartTime());

        if (Duration.between(now, originalStart)
                .compareTo(Duration.ofHours(APPOINTMENT_MODIFICATION_CUTOFF_HOURS)) < 0) {
            throw new IllegalArgumentException(
                    "Appointments must be rescheduled at least "
                            + "24 hours before their scheduled start."
            );
        }

        validateRescheduleRequest(request);

        Doctor doctor = doctorRepository.findByIdForUpdate(
                        appointment.getDoctor().getDoctorId()
                )
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "The assigned Doctor is inactive."
                        )
                );

        LocalTime newEndTime = calculateEndTime(
                request.startTime(),
                request.visitType()
        );

        validateBookingLeadTime(
                request.appointmentDate(),
                request.startTime()
        );

        validateDoctorSchedule(
                doctor,
                request.appointmentDate(),
                request.startTime(),
                newEndTime
        );

        validateBranchOperatingHours(
                appointment.getBranch(),
                request.appointmentDate(),
                request.startTime(),
                newEndTime
        );

        validateAvailability(
                doctor,
                request.appointmentDate(),
                request.startTime(),
                newEndTime,
                appointment.getAppointmentId()
        );

        AppointmentVisitType oldVisitType = appointment.getVisitType();
        LocalDate oldDate = appointment.getAppointmentDate();
        LocalTime oldStartTime = appointment.getStartTime();

        LocalTime oldEndTime = calculateEndTime(
                oldStartTime,
                oldVisitType
        );

        AppointmentStatus oldStatus = appointment.getStatus();

        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(request.startTime());
        appointment.setVisitType(request.visitType());

        if (request.reason() != null
                && !request.reason().isBlank()) {
            appointment.setReason(normalizeReason(request.reason()));
        }

        // A reminder for the previous appointment time must not be reused.
        appointment.setReminderSentAt(null);

        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        recordHistory(
                savedAppointment,
                AppointmentHistoryAction.RESCHEDULED,
                oldVisitType,
                savedAppointment.getVisitType(),
                oldDate,
                oldStartTime,
                savedAppointment.getAppointmentDate(),
                savedAppointment.getStartTime(),
                oldStatus,
                savedAppointment.getStatus(),
                request.reason(),
                actor
        );

        eventPublisher.publishEvent(
                new AppointmentRescheduledEvent(
                        appointment.getPatient().getEmail(),
                        appointment.getPatient().getFullName(),
                        appointment.getDoctor().getFullName(),
                        appointment.getBranch().getBranchName(),
                        oldDate,
                        oldStartTime,
                        oldEndTime,
                        savedAppointment.getAppointmentDate(),
                        savedAppointment.getStartTime(),
                        newEndTime,
                        savedAppointment.getVisitType().name()
                )
        );

        return toAppointmentResponse(savedAppointment);
    }

    // =========================================================
    // CANCELLATION
    // =========================================================

    public AppointmentResponse cancelAppointment(
            Long appointmentId,
            AppointmentCancellationRequest request,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        if (request == null
                || request.reason() == null
                || request.reason().isBlank()) {
            throw new IllegalArgumentException(
                    "A cancellation reason is required."
            );
        }

        Appointment appointment = appointmentRepository.findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );

        validateAppointmentAccess(appointment, actor);

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Only confirmed appointments can be cancelled."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime appointmentStart = appointment.getAppointmentDate()
                .atTime(appointment.getStartTime());

        if (Duration.between(now, appointmentStart)
                .compareTo(Duration.ofHours(APPOINTMENT_MODIFICATION_CUTOFF_HOURS)) < 0) {
            throw new IllegalArgumentException(
                    "Appointments must be cancelled at least "
                            + "24 hours before their scheduled start."
            );
        }

        AppointmentVisitType oldVisitType = appointment.getVisitType();
        LocalDate oldDate = appointment.getAppointmentDate();
        LocalTime oldStartTime = appointment.getStartTime();
        AppointmentStatus oldStatus = appointment.getStatus();

        appointment.setStatus(AppointmentStatus.CANCELLED);

        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        recordHistory(
                savedAppointment,
                AppointmentHistoryAction.CANCELLED,
                oldVisitType,
                oldVisitType,
                oldDate,
                oldStartTime,
                oldDate,
                oldStartTime,
                oldStatus,
                AppointmentStatus.CANCELLED,
                request.reason(),
                actor
        );

        eventPublisher.publishEvent(
                new AppointmentCancelledEvent(
                        appointment.getPatient().getEmail(),
                        appointment.getPatient().getFullName(),
                        appointment.getDoctor().getFullName(),
                        appointment.getBranch().getBranchName(),
                        oldDate,
                        oldStartTime,
                        calculateEndTime(oldStartTime, oldVisitType),
                        oldVisitType.name(),
                        request.reason()
                )
        );

        return toAppointmentResponse(savedAppointment);
    }

    // =========================================================
    // STATUS MANAGEMENT
    // =========================================================

    public AppointmentResponse updateAppointmentStatus(
            Long appointmentId,
            AppointmentStatus newStatus,
            String reason,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Appointment status is required."
            );
        }

        if (newStatus == AppointmentStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Use the cancellation operation to cancel appointments."
            );
        }

        Appointment appointment = appointmentRepository.findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );

        validateAppointmentAccess(appointment, actor);

        AppointmentStatus oldStatus = appointment.getStatus();

        if (!isValidStatusTransition(appointment, newStatus, actor.getRole())) {
            throw new IllegalArgumentException(
                    "The requested appointment status transition is not permitted."
            );
        }

        AppointmentHistoryAction action = switch (newStatus) {
            case NO_SHOW -> AppointmentHistoryAction.NO_SHOW;
            case AWAITING_TEST_RESULTS -> AppointmentHistoryAction.AWAITING_TEST_RESULTS;
            case COMPLETED -> AppointmentHistoryAction.COMPLETED;
            default -> AppointmentHistoryAction.STATUS_CHANGED;
        };

        appointment.setStatus(newStatus);

        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        recordHistory(
                savedAppointment,
                action,
                savedAppointment.getVisitType(),
                savedAppointment.getVisitType(),
                savedAppointment.getAppointmentDate(),
                savedAppointment.getStartTime(),
                savedAppointment.getAppointmentDate(),
                savedAppointment.getStartTime(),
                oldStatus,
                newStatus,
                reason,
                actor
        );

        return toAppointmentResponse(savedAppointment);
    }

    private boolean isValidStatusTransition(
            Appointment appointment,
            AppointmentStatus newStatus,
            UserRole role
    ) {
        AppointmentStatus oldStatus = appointment.getStatus();

        if (oldStatus == AppointmentStatus.EXPIRED
                && newStatus == AppointmentStatus.NO_SHOW) {

            LocalTime endTime = calculateEndTime(
                    appointment.getStartTime(),
                    appointment.getVisitType()
            );

            LocalDateTime appointmentEnd =
                    appointment.getAppointmentDate().atTime(endTime);

            return !LocalDateTime.now().isBefore(appointmentEnd)
                    && (role == UserRole.DOCTOR
                    || role == UserRole.RECEPTIONIST);
        }

        if (role != UserRole.DOCTOR) {
            return false;
        }

        if (newStatus != AppointmentStatus.AWAITING_TEST_RESULTS
                && newStatus != AppointmentStatus.COMPLETED) {
            return false;
        }

        List<OrderedTest> orderedTests =
                orderedTestRepository
                        .findAllByAppointmentAppointmentIdOrderByCreatedAtAsc(
                                appointment.getAppointmentId()
                        );

        if (oldStatus == AppointmentStatus.CONFIRMED
                && newStatus == AppointmentStatus.AWAITING_TEST_RESULTS) {
            return !orderedTests.isEmpty();
        }

        if (oldStatus == AppointmentStatus.CONFIRMED
                && newStatus == AppointmentStatus.COMPLETED) {
            return orderedTests.isEmpty();
        }

        if (oldStatus == AppointmentStatus.AWAITING_TEST_RESULTS
                && newStatus == AppointmentStatus.COMPLETED) {

            return !orderedTests.isEmpty()
                    && orderedTests.stream().allMatch(
                    test -> test.getTestStatus()
                            == ClinicalTestStatus.REVIEWED
            );
        }

        return false;
    }

    public List<String> getAvailableAppointmentTimes(
            Long branchId,
            Long doctorId,
            LocalDate appointmentDate,
            AppointmentVisitType visitType,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        Receptionist receptionist = null;

        if (actor.getRole() == UserRole.RECEPTIONIST) {
            receptionist = getActiveReceptionist(actor);

            if (branchId == null
                    || !receptionist.getBranch().getBranchId().equals(branchId)) {
                throw new IllegalArgumentException(
                        "Receptionists can only view availability at their assigned Branch."
                );
            }
        } else if (actor.getRole() != UserRole.PATIENT) {
            throw new IllegalArgumentException(
                    "This operation is not permitted for your account role."
            );
        }

        if (branchId == null || doctorId == null
                || appointmentDate == null || visitType == null) {
            throw new IllegalArgumentException(
                    "Branch, Doctor, date and visit type are required."
            );
        }

        if (appointmentDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Appointment date cannot be in the past."
            );
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .filter(Doctor::isActive)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Active Doctor not found."
                ));

        if (doctor.getBranch() == null
                || !doctor.getBranch().getBranchId().equals(branchId)
                || !doctor.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The selected Doctor does not belong to the selected active Branch."
            );
        }

        Branch branch = doctor.getBranch();
        ClinicDayOfWeek dayOfWeek = ClinicDayOfWeek.valueOf(
                appointmentDate.getDayOfWeek().name()
        );

        BranchOperatingHours hours = branchOperatingHoursRepository
                .findByBranchAndDayOfWeek(branch, dayOfWeek)
                .orElse(null);

        if (hours == null || hours.isClosed()
                || hours.getOpeningTime() == null
                || hours.getClosingTime() == null) {
            return List.of();
        }

        List<DoctorSchedule> schedules = doctorScheduleRepository
                .findAllByDoctorDoctorIdAndDayOfWeekAndActiveTrue(
                        doctorId,
                        dayOfWeek
                );

        int duration = visitType == AppointmentVisitType.LONG
                ? LONG_DURATION_MINUTES
                : STANDARD_DURATION_MINUTES;

        java.util.TreeSet<LocalTime> candidates = new java.util.TreeSet<>();

        for (DoctorSchedule schedule : schedules) {
            boolean effective = (schedule.getEffectiveFrom() == null
                    || !appointmentDate.isBefore(schedule.getEffectiveFrom()))
                    && (schedule.getEffectiveUntil() == null
                    || !appointmentDate.isAfter(schedule.getEffectiveUntil()));

            if (!effective) {
                continue;
            }

            LocalTime start = schedule.getStartTime().isAfter(hours.getOpeningTime())
                    ? schedule.getStartTime() : hours.getOpeningTime();

            LocalTime end = schedule.getEndTime().isBefore(hours.getClosingTime())
                    ? schedule.getEndTime() : hours.getClosingTime();

            int minuteRemainder = start.getMinute() % 15;

            if (minuteRemainder != 0) {
                start = start.plusMinutes(15 - minuteRemainder)
                        .withSecond(0).withNano(0);
            }

            for (LocalTime slot = start; !slot.isAfter(end); ) {
                LocalTime slotEnd = slot.plusMinutes(duration);

                if (slotEnd.isBefore(slot)) {
                    break;
                }

                if (!slotEnd.isAfter(end)) {
                    candidates.add(slot);
                }

                LocalTime nextSlot = slot.plusMinutes(15);

                if (nextSlot.isBefore(slot)) {
                    break;
                }

                slot = nextSlot;
            }
        }

        LocalDateTime now = LocalDateTime.now();

        return candidates.stream()
                .filter(slot -> !LocalDateTime.of(appointmentDate, slot)
                        .isBefore(now.plusMinutes(MINIMUM_BOOKING_LEAD_MINUTES)))
                .filter(slot -> {
                    try {
                        LocalTime end = calculateEndTime(slot, visitType);

                        validateAvailability(
                                doctor, appointmentDate, slot, end, null
                        );

                        return true;
                    } catch (IllegalArgumentException exception) {
                        return false;
                    }
                })
                .map(LocalTime::toString)
                .toList();
    }

    // =========================================================
    // APPOINTMENT RETRIEVAL
    // =========================================================

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );

        return toAppointmentResponse(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getPatientAppointments(
            Long patientId,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Patient not found."
                        )
                );

        validatePatientAccess(patient, actor);

        return appointmentRepository
                .findAllByPatientOrderByAppointmentDateDescStartTimeDesc(patient)
                .stream()
                .map(this::toAppointmentResponse)
                .toList();
    }

    @Transactional
    public List<AppointmentResponse> getDoctorAppointments(
            Long doctorId,
            LocalDate appointmentDate,
            UserAccount actor
    ) {
        validateActorAccount(actor, UserRole.DOCTOR);

        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Doctor profile is linked to this account."
                        )
                );

        if (!doctor.getDoctorId().equals(doctorId)) {
            throw new AccessDeniedException(
                    "Doctors can only view their own appointments."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        List<Appointment> appointments = appointmentRepository
                .findAllByDoctorAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        doctor,
                        appointmentDate,
                        DOCTOR_APPOINTMENT_STATUSES
                );

        for (Appointment appointment : appointments) {
            if (appointment.getStatus() == AppointmentStatus.CONFIRMED) {

                LocalTime endTime = calculateEndTime(
                        appointment.getStartTime(),
                        appointment.getVisitType()
                );

                LocalDateTime appointmentEnd =
                        appointment.getAppointmentDate().atTime(endTime);

                if (!now.isBefore(appointmentEnd)) {
                    AppointmentStatus oldStatus = appointment.getStatus();

                    appointment.setStatus(AppointmentStatus.EXPIRED);

                    Appointment savedAppointment =
                            appointmentRepository.save(appointment);

                    recordHistory(
                            savedAppointment,
                            AppointmentHistoryAction.STATUS_CHANGED,
                            appointment.getVisitType(),
                            appointment.getVisitType(),
                            appointment.getAppointmentDate(),
                            appointment.getStartTime(),
                            appointment.getAppointmentDate(),
                            appointment.getStartTime(),
                            oldStatus,
                            AppointmentStatus.EXPIRED,
                            "Automatically expired after the scheduled end time.",
                            actor
                    );
                }
            }
        }

        return appointments.stream()
                .map(this::toAppointmentResponse)
                .toList();
    }


    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorCompletedAppointments(
            Long doctorId,
            LocalDate appointmentDate,
            UserAccount actor
    ) {
        validateActorAccount(actor, UserRole.DOCTOR);

        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Doctor profile is linked to this account."
                        )
                );

        if (!doctor.getDoctorId().equals(doctorId)) {
            throw new AccessDeniedException(
                    "Doctors can only view their own appointments."
            );
        }

        List<Appointment> appointments = appointmentRepository
                .findAllByDoctorAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        doctor,
                        appointmentDate,
                        List.of(AppointmentStatus.COMPLETED)
                );

        return appointments.stream()
                .map(this::toAppointmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getBranchAppointments(
            LocalDate appointmentDate,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);
        if (appointmentDate == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        return appointmentRepository
                .findAllByBranchBranchIdAndAppointmentDateOrderByStartTimeAsc(
                        receptionist.getBranch().getBranchId(), appointmentDate
                )
                .stream().map(this::toAppointmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentHistoryResponse> getAppointmentHistory(
            Long appointmentId,
            UserAccount actor
    ) {
        validateActiveActor(actor);

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );

        validateAppointmentAccess(appointment, actor);

        return appointmentHistoryRepository
                .findAllByAppointmentAppointmentIdOrderByChangedAtDesc(
                        appointmentId
                )
                .stream()
                .map(this::toHistoryResponse)
                .toList();
    }

    // =========================================================
    // AVAILABILITY VALIDATION
    // =========================================================

    private void validateBookingLeadTime(
            LocalDate appointmentDate,
            LocalTime startTime
    ) {
        if (appointmentDate == null || startTime == null) {
            throw new IllegalArgumentException(
                    "Appointment date and start time are required."
            );
        }

        LocalDateTime requestedStart = appointmentDate.atTime(startTime);
        LocalDateTime earliestAllowed =
                LocalDateTime.now().plusMinutes(MINIMUM_BOOKING_LEAD_MINUTES);

        if (requestedStart.isBefore(earliestAllowed)) {
            throw new IllegalArgumentException(
                    "Appointments must be booked at least "
                            + "10 minutes in advance."
            );
        }

        if (startTime.getSecond() != 0
                || startTime.getNano() != 0
                || startTime.getMinute() % 15 != 0) {
            throw new IllegalArgumentException(
                    "Appointment start times must align "
                            + "with 15-minute intervals."
            );
        }
    }

    private void validateDoctorSchedule(
            Doctor doctor,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime
    ) {
        ClinicDayOfWeek dayOfWeek =
                ClinicDayOfWeek.valueOf(date.getDayOfWeek().name());

        List<DoctorSchedule> schedules =
                doctorScheduleRepository
                        .findAllByDoctorDoctorIdAndDayOfWeekAndActiveTrue(
                                doctor.getDoctorId(),
                                dayOfWeek
                        );

        boolean covered = schedules.stream().anyMatch(schedule -> {
            boolean effectiveFromValid =
                    schedule.getEffectiveFrom() == null
                            || !date.isBefore(schedule.getEffectiveFrom());

            boolean effectiveUntilValid =
                    schedule.getEffectiveUntil() == null
                            || !date.isAfter(schedule.getEffectiveUntil());

            return effectiveFromValid
                    && effectiveUntilValid
                    && !startTime.isBefore(schedule.getStartTime())
                    && !endTime.isAfter(schedule.getEndTime());
        });

        if (!covered) {
            throw new IllegalArgumentException(
                    "The requested time is outside the Doctor's working schedule."
            );
        }
    }

    private void validateBranchOperatingHours(
            Branch branch,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime
    ) {
        ClinicDayOfWeek dayOfWeek =
                ClinicDayOfWeek.valueOf(date.getDayOfWeek().name());

        BranchOperatingHours operatingHours =
                branchOperatingHoursRepository
                        .findByBranchAndDayOfWeek(branch, dayOfWeek)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Branch operating hours are not configured "
                                                + "for the requested day."
                                )
                        );

        if (operatingHours.isClosed()) {
            throw new IllegalArgumentException(
                    "The Branch is closed on the requested day."
            );
        }

        if (operatingHours.getOpeningTime() == null
                || operatingHours.getClosingTime() == null
                || startTime.isBefore(operatingHours.getOpeningTime())
                || endTime.isAfter(operatingHours.getClosingTime())) {
            throw new IllegalArgumentException(
                    "The requested appointment is outside Branch operating hours."
            );
        }
    }

    private void validateAvailability(
            Doctor doctor,
            LocalDate date,
            LocalTime requestedStart,
            LocalTime requestedEnd,
            Long excludedAppointmentId
    ) {
        List<Appointment> existingAppointments =
                appointmentRepository
                        .findAllByDoctorAndAppointmentDateAndStatusIn(
                                doctor,
                                date,
                                DOCTOR_APPOINTMENT_STATUSES
                        );

        for (Appointment existing : existingAppointments) {
            if (excludedAppointmentId != null
                    && existing.getAppointmentId().equals(excludedAppointmentId)) {
                continue;
            }

            LocalTime existingStart = existing.getStartTime();
            LocalTime existingEnd = calculateEndTime(
                    existingStart,
                    existing.getVisitType()
            );

            boolean overlaps =
                    requestedStart.isBefore(existingEnd)
                            && requestedEnd.isAfter(existingStart);

            if (overlaps) {
                throw new IllegalArgumentException(
                        "The requested appointment slot is unavailable."
                );
            }
        }
    }

    // =========================================================
    // VALIDATION HELPERS
    // =========================================================

    private void validateBookingRequest(
            AppointmentBookingRequest request
    ) {
        if (request == null
                || request.doctorId() == null
                || request.appointmentDate() == null
                || request.startTime() == null
                || request.visitType() == null
                || request.appointmentType() == null
                || request.reason() == null
                || request.reason().isBlank()) {
            throw new IllegalArgumentException(
                    "All required appointment booking fields must be provided, including the appointment reason."
            );
        }

        if (request.reason().trim().length() > 500) {
            throw new IllegalArgumentException(
                    "Appointment reason cannot exceed 500 characters."
            );
        }
    }

    private void validateRescheduleRequest(
            AppointmentRescheduleRequest request
    ) {
        if (request == null
                || request.appointmentDate() == null
                || request.startTime() == null
                || request.visitType() == null) {
            throw new IllegalArgumentException(
                    "Date, start time and visit type are required for rescheduling."
            );
        }
    }

    private void validateActiveActor(UserAccount actor) {
        if (actor == null || !actor.isActive()) {
            throw new IllegalArgumentException(
                    "An active authenticated account is required."
            );
        }
    }

    private void validateActorAccount(
            UserAccount actor,
            UserRole requiredRole
    ) {
        validateActiveActor(actor);

        if (actor.getRole() != requiredRole) {
            throw new IllegalArgumentException(
                    "This operation is not permitted for your account role."
            );
        }
    }

    private Receptionist getActiveReceptionist(UserAccount actor) {
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Receptionist::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Receptionist profile is linked to this account."
                        )
                );

        if (receptionist.getBranch() == null
                || !receptionist.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The Receptionist's assigned Branch is inactive."
            );
        }

        return receptionist;
    }

    private void validateAppointmentAccess(
            Appointment appointment,
            UserAccount actor
    ) {
        switch (actor.getRole()) {
            case PATIENT -> {
                Patient patient = patientRepository
                        .findByUserAccountUserAccountId(actor.getUserAccountId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Patient profile not found."
                                )
                        );

                if (!appointment.getPatient().getPatientId()
                        .equals(patient.getPatientId())) {
                    throw new AccessDeniedException(
                            "You cannot access another Patient's appointment."
                    );
                }
            }

            case DOCTOR -> {
                Doctor doctor = doctorRepository
                        .findByUserAccountUserAccountId(actor.getUserAccountId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Doctor profile not found."
                                )
                        );

                if (!appointment.getDoctor().getDoctorId()
                        .equals(doctor.getDoctorId())) {
                    throw new AccessDeniedException(
                            "Doctors can only access their own appointments."
                    );
                }
            }

            case RECEPTIONIST -> {
                Receptionist receptionist = getActiveReceptionist(actor);

                if (!appointment.getBranch().getBranchId()
                        .equals(receptionist.getBranch().getBranchId())) {
                    throw new AccessDeniedException(
                            "Receptionists can only access appointments "
                                    + "at their assigned Branch."
                    );
                }
            }
        }
    }

    private void validatePatientAccess(
            Patient patient,
            UserAccount actor
    ) {
        if (actor.getRole() == UserRole.PATIENT) {
            Patient authenticatedPatient = patientRepository
                    .findByUserAccountUserAccountId(actor.getUserAccountId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Patient profile not found."
                            )
                    );

            if (!authenticatedPatient.getPatientId()
                    .equals(patient.getPatientId())) {
                throw new AccessDeniedException(
                        "You cannot access another Patient's appointments."
                );
            }
        } else if (actor.getRole() == UserRole.RECEPTIONIST) {
            Receptionist receptionist = getActiveReceptionist(actor);

            boolean hasAppointmentAtBranch =
                    appointmentRepository
                            .findAllByPatientOrderByAppointmentDateDescStartTimeDesc(
                                    patient
                            )
                            .stream()
                            .anyMatch(appointment ->
                                    appointment.getBranch().getBranchId()
                                            .equals(receptionist.getBranch().getBranchId())
                            );

            if (!hasAppointmentAtBranch) {
                throw new AccessDeniedException(
                        "This Patient has no appointments at your assigned Branch."
                );
            }
        } else {
            throw new AccessDeniedException(
                    "Doctors cannot access Patient appointment lists through this operation."
            );
        }
    }

    // =========================================================
    // APPOINTMENT CALCULATIONS
    // =========================================================

    private LocalTime calculateEndTime(
            LocalTime startTime,
            AppointmentVisitType visitType
    ) {
        if (startTime == null || visitType == null) {
            throw new IllegalArgumentException(
                    "Start time and visit type are required."
            );
        }

        int duration = switch (visitType) {
            case STANDARD -> STANDARD_DURATION_MINUTES;
            case LONG -> LONG_DURATION_MINUTES;
        };

        if (startTime.getSecond() != 0 || startTime.getNano() != 0) {
            throw new IllegalArgumentException(
                    "Appointment start time cannot contain seconds or nanoseconds."
            );
        }

        if (startTime.plusMinutes(duration).isBefore(startTime)) {
            throw new IllegalArgumentException(
                    "Appointment cannot extend beyond midnight."
            );
        }

        return startTime.plusMinutes(duration);
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        return reason.trim();
    }

    // =========================================================
    // HISTORY RECORDING
    // =========================================================

    private void recordHistory(
            Appointment appointment,
            AppointmentHistoryAction action,
            AppointmentVisitType oldVisitType,
            AppointmentVisitType newVisitType,
            LocalDate oldDate,
            LocalTime oldStartTime,
            LocalDate newDate,
            LocalTime newStartTime,
            AppointmentStatus oldStatus,
            AppointmentStatus newStatus,
            String reason,
            UserAccount actor
    ) {
        AppointmentHistory history = new AppointmentHistory();

        history.setAppointment(appointment);
        history.setActionType(action);
        history.setOldVisitType(oldVisitType);
        history.setNewVisitType(newVisitType);
        history.setOldAppointmentDate(oldDate);
        history.setOldStartTime(oldStartTime);
        history.setNewAppointmentDate(newDate);
        history.setNewStartTime(newStartTime);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setReason(normalizeReason(reason));
        history.setChangedByAccount(actor);

        appointmentHistoryRepository.save(history);
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private AppointmentResponse toAppointmentResponse(
            Appointment appointment
    ) {
        LocalTime endTime = calculateEndTime(
                appointment.getStartTime(),
                appointment.getVisitType()
        );

        return new AppointmentResponse(
                appointment.getAppointmentId(),
                appointment.getPatient().getPatientId(),
                appointment.getPatient().getFullName(),
                appointment.getDoctor().getDoctorId(),
                appointment.getDoctor().getFullName(),
                appointment.getBranch().getBranchId(),
                appointment.getBranch().getBranchName(),
                appointment.getAppointmentDate(),
                appointment.getStartTime(),
                endTime,
                appointment.getVisitType(),
                appointment.getAppointmentType(),
                appointment.getStatus(),
                appointment.getReason(),
                appointment.getCreatedAt()
        );
    }

    private AppointmentHistoryResponse toHistoryResponse(
            AppointmentHistory history
    ) {
        UserAccount changedBy = history.getChangedByAccount();

        String changedByName = resolveActorName(changedBy);

        return new AppointmentHistoryResponse(
                history.getAppointmentHistoryId(),
                history.getActionType(),
                history.getOldVisitType(),
                history.getNewVisitType(),
                history.getOldAppointmentDate(),
                history.getOldStartTime(),
                history.getNewAppointmentDate(),
                history.getNewStartTime(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getReason(),
                changedBy != null ? changedBy.getUserAccountId() : null,
                changedByName,
                history.getChangedAt()
        );
    }

    private String resolveActorName(UserAccount account) {
        if (account == null) {
            return null;
        }

        return switch (account.getRole()) {
            case PATIENT -> patientRepository
                    .findByUserAccountUserAccountId(account.getUserAccountId())
                    .map(Patient::getFullName)
                    .orElse(account.getEmail());

            case DOCTOR -> doctorRepository
                    .findByUserAccountUserAccountId(account.getUserAccountId())
                    .map(Doctor::getFullName)
                    .orElse(account.getEmail());

            case RECEPTIONIST -> receptionistRepository
                    .findByUserAccountUserAccountId(account.getUserAccountId())
                    .map(Receptionist::getFullName)
                    .orElse(account.getEmail());
        };
    }
}
