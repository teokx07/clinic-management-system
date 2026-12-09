package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.RescheduleRow;
import com.clinic.management.receptionist.workspace.dto.RescheduleForm;
import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.receptionist.workspace.repository.RescheduleRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class RescheduleService {

    public static final int RESERVATION_MINUTES = 30;

    private final RescheduleRequestRepository requestRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final SlotChecker slotChecker;

    public RescheduleService(RescheduleRequestRepository requestRepository,
                             AppointmentRepository appointmentRepository,
                             DoctorRepository doctorRepository,
                             SlotChecker slotChecker) {
        this.requestRepository = requestRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.slotChecker = slotChecker;
    }

    @Transactional(readOnly = true)
    public List<RescheduleRow> search(Long appointmentId, String status) {
        boolean all = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status);
        RescheduleStatus st = null;
        if (!all) {
            try {
                st = RescheduleStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Unknown status: " + status);
            }
        }
        List<RescheduleRequest> list = requestRepository.search(
                appointmentId == null ? 0 : appointmentId, all,
                all ? RescheduleStatus.PENDING : st);
        return list.stream().map(this::row).toList();
    }

    @Transactional(readOnly = true)
    public RescheduleRow get(Long id) {
        return row(requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reschedule request not found.")));
    }

    @Transactional
    public RescheduleRequest submit(RescheduleForm form, Long receptionistId) {
        if (receptionistId == null) {
            throw new BusinessRuleException("Your receptionist ID is missing from the session, so the request cannot be recorded.");
        }
        Appointment a = appointmentRepository.findById(form.getAppointmentId())
                .orElseThrow(() -> new BusinessRuleException("appointmentId", "No appointment with ID "
                        + form.getAppointmentId() + "."));
        if (a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("appointmentId",
                    "Only CONFIRMED appointments can be rescheduled (this one is " + a.getStatus() + ").");
        }
        if (requestRepository.existsByAppointmentIdAndStatus(a.getAppointmentId(), RescheduleStatus.PENDING)) {
            throw new BusinessRuleException("appointmentId", "This appointment already has a pending reschedule request.");
        }
        if (form.getProposedDate().equals(a.getAppointmentDate()) && form.getProposedTime().equals(a.getStartTime())) {
            throw new BusinessRuleException("proposedTime", "The proposed time is the same as the current appointment.");
        }
        LocalDateTime proposed = LocalDateTime.of(form.getProposedDate(), form.getProposedTime());
        if (!proposed.isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("proposedDate", "The proposed date and time must be in the future.");
        }
        try {
            slotChecker.requireAvailable(
                    a.getDoctor().getDoctorId(),
                    a.getBranch().getBranchId(),
                    form.getProposedDate(),
                    form.getProposedTime(),
                    a.getVisitType(),
                    a.getAppointmentId());
        } catch (BusinessRuleException ex) {
            throw new BusinessRuleException("proposedTime", ex.getMessage());
        }

        LocalTime endTime = SlotChecker.endTime(form.getProposedTime(), a.getVisitType());
        RescheduleRequest r = new RescheduleRequest();
        r.setAppointmentId(a.getAppointmentId());
        r.setRequestedDate(form.getProposedDate());
        r.setRequestedStartTime(form.getProposedTime());
        r.setRequestedEndTime(endTime);
        r.setReason(form.getReason().trim());
        r.setStatus(RescheduleStatus.PENDING);
        return requestRepository.save(r);
    }

    private RescheduleRow row(RescheduleRequest r) {
        Appointment a = appointmentRepository.findById(r.getAppointmentId()).orElse(null);
        String patient = a == null ? "-" : a.getPatient().getFullName();
        String doctor = a == null ? "-" : doctorRepository.findById(a.getDoctor().getDoctorId())
                .map(Doctor::getFullName).orElse("Doctor #" + a.getDoctor().getDoctorId());
        return new RescheduleRow(r, a, patient, doctor);
    }
}