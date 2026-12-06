
package com.clinic.management.clinicaltest.dto;

import com.clinic.management.common.enums.ClinicalTestStatus;

import java.time.LocalDateTime;

public record TestResultHistoryResponse(
        Long testResultHistoryId,
        Long orderedTestId,
        String previousResultValue,
        String previousResultNotes,
        ClinicalTestStatus previousTestStatus,
        String previousRecordedByReceptionistName,
        String previousReviewedByDoctorName,
        String changedByReceptionistName,
        String changeReason,
        LocalDateTime previousRecordedAt,
        LocalDateTime previousReviewedAt,
        LocalDateTime changedAt
) {
}
