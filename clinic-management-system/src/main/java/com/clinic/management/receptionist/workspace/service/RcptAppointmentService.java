package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.AppointmentForm;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.AppointmentRow;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.integration.PatientDirectory;
import com.clinic.management.receptionist.workspace.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Receptionist side of Appointment Management: view / monitor, create walk-in (or scheduled) appointments after
 * an availability check, cancel when permitted. It never approves, rejects or confirms online requests.
 */
@Service
public class RcptAppointmentService {

    private final RcptAppointmentRepository appointmentRepository;
    private final RcptDoctorRepository doctorRepository;
    private final ClinicBranchRepository branchRepository;
    private final RescheduleRequestRepository rescheduleRepository;
    private final PatientDirectory patientDirectory;
    private final SlotChecker slotChecker;

    public RcptAppointmentService(RcptAppointmentRepository appointmentRepository, RcptDoctorRepository doctorRepository,
                              ClinicBranchRepository branchRepository, RescheduleRequestRepository rescheduleRepository,
                              PatientDirectory patientDirectory, SlotChecker slotChecker) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.branchRepository = branchRepository;
        this.rescheduleRepository = rescheduleRepository;
        this.patientDirectory = patientDirectory;
        this.slotChecker = slotChecker;
    }

    @Transactional(readOnly = true)
    public List<AppointmentRow> search(Long appointmentId, Long patientId, Long doctorId, Long branchId,
                                       String status, LocalDate from, LocalDate to) {
        boolean all = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status);
        AppointmentStatus st = null;
        if (!all) {
            try {
                st = AppointmentStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Unknown status: " + status);
            }
        }
        LocalDate f = from == null ? LocalDate.of(2000, 1, 1) : from;
        LocalDate t = to == null ? LocalDate.of(2999, 12, 31) : to;
        if (f.isAfter(t)) {
            throw new BusinessRuleException("The 'from' date must not be after the 'to' date.");
        }
        List<RcptAppointment> list = appointmentRepository.search(n(appointmentId), n(patientId), n(doctorId), n(branchId),
                all, all ? AppointmentStatus.PENDING : st, f, t);
        return toRows(list);
    }

    @Transactional(readOnly = true)
    public RcptAppointment get(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));
    }

    @Transactional(readOnly = true)
    public AppointmentRow getRow(Long id) {
        return toRows(List.of(get(id))).get(0);
    }

    @Transactional(readOnly = true)
    public List<AppointmentRow> toRows(List<RcptAppointment> list) {
        Map<Long, String> doctors = new HashMap<>();
        Map<Long, String> branches = new HashMap<>();
        Map<Long, String> patients = new HashMap<>();
        return list.stream().map(a -> new AppointmentRow(a,
                patients.computeIfAbsent(a.getPatientId(), patientDirectory::displayName),
                doctors.computeIfAbsent(a.getDoctorId(), id -> doctorRepository.findById(id)
                        .map(RcptDoctor::getFullName).orElse("Doctor #" + id)),
                branches.computeIfAbsent(a.getBranchId(), id -> branchRepository.findById(id)
                        .map(ClinicBranch::getBranchName).orElse("Branch #" + id)))).toList();
    }

    @Transactional(readOnly = true)
    public Map<AppointmentStatus, Long> statusCounts() {
        Map<AppointmentStatus, Long> m = new java.util.EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus s : AppointmentStatus.values()) {
            m.put(s, appointmentRepository.countByStatus(s));
        }
        return m;
    }

    /** Availability check shown before creating a walk-in appointment. */
    @Transactional(readOnly = true)
    public List<LocalTime> availability(Long doctorId, LocalDate date, VisitType visit) {
        RcptDoctor d = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessRuleException("The selected doctor does not exist."));
        return slotChecker.freeStarts(doctorId, d.getBranchId(), date, visit);
    }

    @Transactional
    public RcptAppointment create(AppointmentForm form, Long receptionistId) {
        if (!patientDirectory.exists(form.getPatientId())) {
            throw new BusinessRuleException("patientId", "No patient with ID " + form.getPatientId()
                    + ". Register the patient first (Patient Management).");
        }
        RcptDoctor doctor = doctorRepository.findById(form.getDoctorId())
                .orElseThrow(() -> new BusinessRuleException("doctorId", "The selected doctor does not exist."));
        form.setBranchId(doctor.getBranchId()); // the appointment takes place at the doctor's branch
        LocalDate date = form.getAppointmentDate();
        LocalTime time = form.getAppointmentTime();
        if (date.isBefore(LocalDate.now())
                || (date.equals(LocalDate.now()) && time.isBefore(SlotChecker.currentBlockStart()))) {
            throw new BusinessRuleException("appointmentDate", "The appointment time has already passed.");
        }
        try {
            slotChecker.requireAvailable(form.getDoctorId(), form.getBranchId(), date, time, form.getVisitType(), null);
        } catch (BusinessRuleException ex) {
            throw new BusinessRuleException("appointmentTime", ex.getMessage());
        }
        RcptAppointment a = new RcptAppointment();
        a.setPatientId(form.getPatientId());
        a.setDoctorId(form.getDoctorId());
        a.setBranchId(form.getBranchId());
        a.setCreatedByReceptionistId(receptionistId);
        a.setAppointmentType(form.getAppointmentType());
        a.setVisitType(form.getVisitType());
        a.setAppointmentDate(date);
        a.setAppointmentTime(time);
        a.setReason(form.getReason().trim());
        a.setStatus(AppointmentStatus.CONFIRMED); // the doctor was checked as available, so no doctor approval needed
        a.setReservationExpiresAt(null);
        a.setCreatedAt(LocalDateTime.now());
        return appointmentRepository.save(a);
    }

    /** Only PENDING or CONFIRMED appointments can be cancelled. The record is kept. */
    @Transactional
    public void cancel(Long id) {
        RcptAppointment a = get(id);
        if (a.getStatus() != AppointmentStatus.PENDING && a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("Only pending or confirmed appointments can be cancelled (this one is "
                    + a.getStatus() + ").");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        a.setReservationExpiresAt(null);
        appointmentRepository.save(a);
        // a cancelled appointment cannot be rescheduled: release the slot held by its pending request
        for (RescheduleRequest r : rescheduleRepository.findByAppointmentIdAndStatus(id, RescheduleStatus.PENDING)) {
            r.setStatus(RescheduleStatus.EXPIRED);
            r.setReservationExpiresAt(null);
            r.setDecisionNote("Appointment was cancelled.");
            rescheduleRepository.save(r);
        }
    }

    private static long n(Long v) {
        return v == null ? 0 : v;
    }
}
