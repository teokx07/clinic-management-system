package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.PatientForm;
import com.clinic.management.receptionist.workspace.dto.PatientInfo;
import com.clinic.management.receptionist.workspace.repository.PatientJdbcRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class PatientManagementService {

    private final PatientJdbcRepository patients;
    private final AppointmentRepository appointmentRepository;
    private final com.clinic.management.receptionist.workspace.security.BranchScope scope;

    public PatientManagementService(PatientJdbcRepository patients, AppointmentRepository appointmentRepository,
                                    com.clinic.management.receptionist.workspace.security.BranchScope scope) {
        this.scope = scope;
        this.patients = patients;
        this.appointmentRepository = appointmentRepository;
    }

    public List<PatientInfo> search(String keyword) {
        return patients.search(keyword);
    }

    public PatientInfo get(Long id) {
        return patients.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found."));
    }

    @Transactional(readOnly = true)
    public List<Appointment> history(Long patientId) {
        return appointmentRepository.searchForReceptionist(
                0, patientId, 0, scope.current() == null ? 0 : scope.current(), true, null,
                LocalDate.of(2000, 1, 1), LocalDate.of(2999, 12, 31));
    }

    public PatientForm toForm(PatientInfo p) {
        PatientForm f = new PatientForm();
        f.setFullName(p.fullName());
        f.setEmail(p.email());
        f.setPhone(p.phone());
        f.setDateOfBirth(p.dateOfBirth());
        f.setGender(p.gender());
        f.setAddress(p.address());
        return f;
    }

    public Long register(PatientForm form) {
        checkUnique(form, null);
        return patients.insert(form);
    }

    public void update(Long id, PatientForm form) {
        get(id);
        checkUnique(form, id);
        patients.update(id, form);
    }

    private void checkUnique(PatientForm form, Long ownId) {
        if (patients.emailTaken(form.getEmail().trim(), ownId)) {
            throw new BusinessRuleException("email", "Another patient already uses this email address.");
        }
        if (patients.phoneTaken(form.getPhone().trim(), ownId)) {
            throw new BusinessRuleException("phone", "This phone number is already registered.");
        }
    }
}