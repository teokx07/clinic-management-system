package com.clinic.management.receptionist.workspace.integration;

import com.clinic.management.receptionist.workspace.dto.PatientInfo;
import com.clinic.management.receptionist.workspace.repository.PatientJdbcRepository;
import org.springframework.stereotype.Component;

/**
 * Implementation of {@link PatientDirectory}: reads the shared `patients` table (no dependency on the Patient
 * module's classes, so it keeps working when the Patient module changes packages).
 */
@Component
public class PatientServiceDirectory implements PatientDirectory {

    private final PatientJdbcRepository patients;

    public PatientServiceDirectory(PatientJdbcRepository patients) {
        this.patients = patients;
    }

    @Override
    public boolean exists(Long patientId) {
        return patientId != null && patients.findById(patientId).isPresent();
    }

    @Override
    public String displayName(Long patientId) {
        if (patientId == null) {
            return "-";
        }
        return patients.findById(patientId).map(PatientInfo::fullName).orElse("Patient #" + patientId);
    }

    @Override
    public String emailOf(Long patientId) {
        if (patientId == null) {
            return null;
        }
        return patients.findById(patientId).map(PatientInfo::email)
                .filter(e -> e != null && !e.isBlank()).map(String::trim).orElse(null);
    }
}
