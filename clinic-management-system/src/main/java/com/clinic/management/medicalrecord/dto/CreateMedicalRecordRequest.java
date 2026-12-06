
package com.clinic.management.medicalrecord.dto;

public record CreateMedicalRecordRequest(
        Long appointmentId,
        String symptoms,
        String diagnosis,
        String treatmentPlan,
        String doctorNotes
) {
}
