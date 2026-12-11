package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentVisitType;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.AppointmentForm;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.AppointmentRow;
import com.clinic.management.receptionist.workspace.security.BranchScope;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class RcptAppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserAccountRepository userAccountRepository;
    private final SlotChecker slotChecker;
    private final BranchScope scope;
    private final com.clinic.management.receptionist.workspace.repository.PatientJdbcRepository visiblePatients;

    public RcptAppointmentService(AppointmentRepository appointmentRepository,
                                  DoctorRepository doctorRepository,
                                  PatientRepository patientRepository,
                                  UserAccountRepository userAccountRepository,
                                  SlotChecker slotChecker,
                                  BranchScope scope,
                                  com.clinic.management.receptionist.workspace.repository.PatientJdbcRepository visiblePatients) {
        this.visiblePatients = visiblePatients;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userAccountRepository = userAccountRepository;
        this.slotChecker = slotChecker;
        this.scope = scope;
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
        if (scope.current() != null) {
            branchId = scope.current();
        }
        List<Appointment> list = appointmentRepository.searchForReceptionist(
                n(appointmentId), n(patientId), n(doctorId), n(branchId),
                all, all ? AppointmentStatus.CONFIRMED : st, f, t);
        return toRows(list);
    }

    @Transactional(readOnly = true)
    public Appointment get(Long id) {
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));
        scope.require(a.getBranch().getBranchId());
        return a;
    }

    @Transactional(readOnly = true)
    public AppointmentRow getRow(Long id) {
        return toRows(List.of(get(id))).get(0);
    }

    @Transactional(readOnly = true)
    public List<AppointmentRow> toRows(List<Appointment> list) {
        return list.stream().map(a -> new AppointmentRow(
                a,
                a.getPatient().getFullName(),
                a.getDoctor().getFullName(),
                a.getBranch().getBranchName()
        )).toList();
    }

    @Transactional(readOnly = true)
    public Map<AppointmentStatus, Long> statusCounts() {
        Map<AppointmentStatus, Long> m = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus s : AppointmentStatus.values()) {
            m.put(s, 0L);
        }
        Long b = scope.current();
        for (Appointment a : appointmentRepository.searchForReceptionist(0, 0, 0, b == null ? 0 : b, true, null,
                LocalDate.of(2000, 1, 1), LocalDate.of(2999, 12, 31))) {
            m.merge(a.getStatus(), 1L, Long::sum);
        }
        return m;
    }

    @Transactional(readOnly = true)
    public List<LocalTime> availability(Long doctorId, LocalDate date, AppointmentVisitType visit) {
        Doctor d = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessRuleException("The selected doctor does not exist."));
        scope.require(d.getBranch().getBranchId());
        return slotChecker.freeStarts(doctorId, d.getBranch().getBranchId(), date, visit);
    }

    @Transactional
    public Appointment create(AppointmentForm form, Long userAccountId) {
        if (userAccountId == null) {
            throw new BusinessRuleException("Missing logged-in receptionist account.");
        }
        UserAccount creator = userAccountRepository.findById(userAccountId)
                .orElseThrow(() -> new BusinessRuleException("Logged-in account not found."));
        if (visiblePatients.findById(form.getPatientId()).isEmpty()) {
            throw new BusinessRuleException("patientId", "No patient with ID " + form.getPatientId()
                    + " in your branch. Register the patient first (Patient Management).");
        }
        Patient patient = patientRepository.findById(form.getPatientId())
                .orElseThrow(() -> new BusinessRuleException("patientId", "No patient with ID " + form.getPatientId()
                        + ". Register the patient first (Patient Management)."));
        if (!patient.isActive()) {
            throw new BusinessRuleException("patientId", "The selected patient account is inactive.");
        }
        Doctor doctor = doctorRepository.findById(form.getDoctorId())
                .orElseThrow(() -> new BusinessRuleException("doctorId", "The selected doctor does not exist."));

        Long branchId = doctor.getBranch().getBranchId();
        if (!scope.allows(branchId)) {
            throw new BusinessRuleException("doctorId", "Dr. " + doctor.getFullName()
                    + " works at another branch. Choose a doctor from your own branch.");
        }
        form.setBranchId(branchId);

        LocalDate date = form.getAppointmentDate();
        LocalTime time = form.getAppointmentTime();
        if (date.isBefore(LocalDate.now())
                || (date.equals(LocalDate.now()) && time.isBefore(SlotChecker.currentBlockStart()))) {
            throw new BusinessRuleException("appointmentDate", "The appointment time has already passed.");
        }
        try {
            slotChecker.requireAvailable(doctor.getDoctorId(), branchId, date, time, form.getVisitType(), null);
        } catch (BusinessRuleException ex) {
            throw new BusinessRuleException("appointmentTime", ex.getMessage());
        }

        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setBranch(doctor.getBranch());
        a.setAppointmentDate(date);
        a.setStartTime(time);
        a.setVisitType(form.getVisitType());
        a.setAppointmentType(form.getAppointmentType());
        a.setReason(form.getReason().trim());
        a.setStatus(AppointmentStatus.CONFIRMED);
        a.setCreatedByAccount(creator);
        return appointmentRepository.save(a);
    }

    @Transactional
    public void cancel(Long id) {
        Appointment a = get(id);
        if (a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("Only confirmed appointments can be cancelled (this one is "
                    + a.getStatus() + ").");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(a);
    }

    private static long n(Long v) {
        return v == null ? 0 : v;
    }
}