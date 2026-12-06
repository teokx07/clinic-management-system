
package com.clinic.management.medicalrecord.dto;

public record UpdateMedicalRecordRequest(
        String symptoms,
        String diagnosis,
        String treatmentPlan,
        String doctorNotes
) {
}
