
package com.clinic.management.notification.event;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRescheduledEvent(
        String recipientEmail,
        String patientName,
        String doctorName,
        String branchName,
        LocalDate oldAppointmentDate,
        LocalTime oldStartTime,
        LocalTime oldEndTime,
        LocalDate newAppointmentDate,
        LocalTime newStartTime,
        LocalTime newEndTime,
        String visitType
) {
}
