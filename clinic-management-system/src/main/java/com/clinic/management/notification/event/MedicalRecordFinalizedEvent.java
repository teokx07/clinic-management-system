package com.clinic.management.notification.event;

import java.time.LocalDateTime;

public record MedicalRecordFinalizedEvent(
        String recipientEmail,
        String patientName,
        String doctorName,
        String branchName,
        LocalDateTime finalizedAt,
        int versionNumber
) {
}