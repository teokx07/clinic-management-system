package com.clinic.management.receptionist.workspace.integration;

/**
 * What Billing needs to know about a consultation.
 *
 * @param appointmentId the appointment the consultation belongs to
 * @param patientId     the appointment's patient, or null if the appointment module cannot say
 * @param completed     true once the doctor has finished the consultation (appointment status COMPLETED)
 */
public record ConsultationInfo(Long appointmentId, Long patientId, boolean completed) {
}
