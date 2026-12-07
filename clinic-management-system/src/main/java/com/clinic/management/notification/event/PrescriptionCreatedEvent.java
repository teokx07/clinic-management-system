package com.clinic.management.notification.event;

import java.time.LocalDateTime;

public record PrescriptionCreatedEvent(
        String recipientEmail,
        String patientName,
        String doctorName,
        String branchName,
        LocalDateTime prescriptionDate,
        int versionNumber
) {
}