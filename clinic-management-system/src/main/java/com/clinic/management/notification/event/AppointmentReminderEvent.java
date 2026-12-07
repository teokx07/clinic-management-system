
package com.clinic.management.notification.event;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentReminderEvent(
        Long appointmentId,
        String recipientEmail,
        String patientName,
        String doctorName,
        String branchName,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        String visitType
) {
}
