
package com.clinic.management.medicalrecord.dto;

import com.clinic.management.common.enums.MedicalRecordStatus;
import com.clinic.management.common.enums.MedicationDecision;

import java.time.LocalDateTime;

public record MedicalRecordResponse(
        Long medicalRecordId,
        Long appointmentId,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        int versionNumber,
        boolean current,
        String symptoms,
        String diagnosis,
        String treatmentPlan,
        String doctorNotes,
        MedicalRecordStatus recordStatus,
        MedicationDecision medicationDecision,
        String changeReason,
        LocalDateTime createdAt,
        LocalDateTime finalizedAt
) {
}
