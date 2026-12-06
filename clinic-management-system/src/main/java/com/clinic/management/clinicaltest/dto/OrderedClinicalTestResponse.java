
package com.clinic.management.clinicaltest.dto;

import com.clinic.management.common.enums.ClinicalTestStatus;

import java.time.LocalDateTime;

public record OrderedClinicalTestResponse(
        Long orderedTestId,
        Long appointmentId,
        Long clinicalTestTypeId,
        String testName,
        ClinicalTestStatus testStatus,
        String resultValue,
        String resultNotes,
        String orderedByDoctorName,
        String recordedByReceptionistName,
        LocalDateTime recordedAt,
        String reviewedByDoctorName,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt
) {
}
