
package com.clinic.management.appointment.dto;

import com.clinic.management.common.enums.AppointmentVisitType;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRescheduleRequest(
        LocalDate appointmentDate,
        LocalTime startTime,
        AppointmentVisitType visitType,
        String reason
) {
}
