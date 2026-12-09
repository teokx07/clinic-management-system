package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.RescheduleRow;
import com.clinic.management.receptionist.workspace.dto.RescheduleForm;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.integration.PatientDirectory;
import com.clinic.management.receptionist.workspace.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Receptionist side of Reschedule Requests: submit on behalf of a patient and view status / the doctor's decision.
 * Approve / reject belongs to the doctor, and the appointment's date and time are never changed here.
 */
@Service
public class RescheduleService {

    public static final int RESERVATION_MINUTES = 30;

    private final RescheduleRequestRepository requestRepository;
    private final RcptAppointmentRepository appointmentRepository;
    private final RcptDoctorRepository doctorRepository;
    private final PatientDirectory patientDirectory;
    private final SlotChecker slotChecker;

    public RescheduleService(RescheduleRequestRepository requestRepository, RcptAppointmentRepository appointmentRepository,
                             RcptDoctorRepository doctorRepository, PatientDirectory patientDirectory,
                             SlotChecker slotChecker) {
        this.requestRepository = requestRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientDirectory = patientDirectory;
        this.slotChecker = slotChecker;
    }

    /** Pending requests whose 30 minutes have run out become EXPIRED and release the slot. */
    @Transactional
    public int expireDue() {
        List<RescheduleRequest> due = requestRepository.findByStatusAndReservationExpiresAtLessThanEqual(
                RescheduleStatus.PENDING, LocalDateTime.now());
        for (RescheduleRequest r : due) {
            r.setStatus(RescheduleStatus.EXPIRED);
            r.setReservationExpiresAt(null);
        }
        requestRepository.saveAll(due);
        return due.size();
    }

    @Transactional
    public List<RescheduleRow> search(Long appointmentId, String status) {
        expireDue();
        boolean all = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status);
        RescheduleStatus st = null;
        if (!all) {
            try {
                st = RescheduleStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Unknown status: " + status);
            }
        }
        List<RescheduleRequest> list = requestRepository.search(appointmentId == null ? 0 : appointmentId, all,
                all ? RescheduleStatus.PENDING : st);
        return list.stream().map(this::row).toList();
    }

    @Transactional
    public RescheduleRow get(Long id) {
        expireDue();
        return row(requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reschedule request not found.")));
    }

    @Transactional
    public RescheduleRequest submit(RescheduleForm form, Long receptionistId) {
        if (receptionistId == null) {
            throw new BusinessRuleException("Your receptionist ID is missing from the session, so the request cannot be recorded.");
        }
        expireDue();
        RcptAppointment a = appointmentRepository.findById(form.getAppointmentId())
                .orElseThrow(() -> new BusinessRuleException("appointmentId", "No appointment with ID "
                        + form.getAppointmentId() + "."));
        if (a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("appointmentId",
                    "Only CONFIRMED appointments can be rescheduled (this one is " + a.getStatus() + ").");
        }
        if (requestRepository.existsByAppointmentIdAndStatus(a.getId(), RescheduleStatus.PENDING)) {
            throw new BusinessRuleException("appointmentId", "This appointment already has a pending reschedule request.");
        }
        if (form.getProposedDate().equals(a.getAppointmentDate()) && form.getProposedTime().equals(a.getAppointmentTime())) {
            throw new BusinessRuleException("proposedTime", "The proposed time is the same as the current appointment.");
        }
        LocalDateTime proposed = LocalDateTime.of(form.getProposedDate(), form.getProposedTime());
        if (!proposed.isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("proposedDate", "The proposed date and time must be in the future.");
        }
        try {
            // the request keeps the original visit type; the appointment's own current slot does not block it
            slotChecker.requireAvailable(a.getDoctorId(), a.getBranchId(), form.getProposedDate(),
                    form.getProposedTime(), a.getVisitType(), a.getId());
        } catch (BusinessRuleException ex) {
            throw new BusinessRuleException("proposedTime", ex.getMessage());
        }

        LocalDateTime now = LocalDateTime.now();
        RescheduleRequest r = new RescheduleRequest();
        r.setAppointmentId(a.getId());
        r.setRequestedByPatientId(null);
        r.setRequestedByReceptionistId(receptionistId); // exactly one requester field is set
        r.setProposedDate(form.getProposedDate());
        r.setProposedTime(form.getProposedTime());
        r.setReason(form.getReason().trim());
        r.setStatus(RescheduleStatus.PENDING);
        r.setRequestedAt(now);
        r.setReservationExpiresAt(now.plusMinutes(RESERVATION_MINUTES));
        return requestRepository.save(r);
    }

    private RescheduleRow row(RescheduleRequest r) {
        RcptAppointment a = appointmentRepository.findById(r.getAppointmentId()).orElse(null);
        String patient = a == null ? "-" : patientDirectory.displayName(a.getPatientId());
        String doctor = a == null ? "-" : doctorRepository.findById(a.getDoctorId())
                .map(RcptDoctor::getFullName).orElse("Doctor #" + a.getDoctorId());
        return new RescheduleRow(r, a, patient, doctor);
    }
}
