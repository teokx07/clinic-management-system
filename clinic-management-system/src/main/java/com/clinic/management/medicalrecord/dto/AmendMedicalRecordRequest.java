
package com.clinic.management.medicalrecord.dto;

public record AmendMedicalRecordRequest(
        String symptoms,
        String diagnosis,
        String treatmentPlan,
        String doctorNotes,
        String changeReason
) {
}
