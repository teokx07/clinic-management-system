package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.PatientForm;
import com.clinic.management.receptionist.workspace.dto.PatientInfo;
import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.repository.RcptAppointmentRepository;
import com.clinic.management.receptionist.workspace.repository.PatientJdbcRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Receptionist side of Patient Management: search, view, register walk-in patients, update details, see the
 * appointment history. Patients are never deleted. Works on the shared `patients` table through
 * {@link PatientJdbcRepository} (independent of the Patient module's classes).
 */
@Service
public class PatientManagementService {

    private final PatientJdbcRepository patients;
    private final RcptAppointmentRepository appointmentRepository;

    public PatientManagementService(PatientJdbcRepository patients, RcptAppointmentRepository appointmentRepository) {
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

    public List<RcptAppointment> history(Long patientId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(patientId);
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

    /** Registers a walk-in patient (email required, no online account). Returns the new patient id. */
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
