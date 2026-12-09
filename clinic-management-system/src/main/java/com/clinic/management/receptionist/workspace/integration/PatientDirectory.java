package com.clinic.management.receptionist.workspace.integration;

/**
 * INTEGRATION POINT 2 (Patient Management).
 * Billing stores only the patient id. This interface checks that the patient exists and
 * gives a name to display. Implemented by {@link PatientServiceDirectory}.
 */
public interface PatientDirectory {

    boolean exists(Long patientId);

    String displayName(Long patientId);

    /** The patient's email address, or null when the patient or the email does not exist. */
    String emailOf(Long patientId);
}
