
package com.clinic.management.appointment.dto;

import com.clinic.management.common.enums.AppointmentType;
import com.clinic.management.common.enums.AppointmentVisitType;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentBookingRequest(
        Long doctorId,
        LocalDate appointmentDate,
        LocalTime startTime,
        AppointmentVisitType visitType,
        AppointmentType appointmentType,
        String reason
) {
}
