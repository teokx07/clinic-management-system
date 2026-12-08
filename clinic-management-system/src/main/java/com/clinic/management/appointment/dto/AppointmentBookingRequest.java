
package com.clinic.management.appointment.dto;

import com.clinic.management.common.enums.AppointmentType;
import com.clinic.management.common.enums.AppointmentVisitType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentBookingRequest(

        @NotNull(message = "Doctor is required")
        @Positive(message = "Doctor ID must be positive")
        Long doctorId,

        @NotNull(message = "Appointment date is required")
        LocalDate appointmentDate,

        @NotNull(message = "Appointment start time is required")
        LocalTime startTime,

        @NotNull(message = "Visit type is required")
        AppointmentVisitType visitType,

        @NotNull(message = "Appointment type is required")
        AppointmentType appointmentType,

        @NotBlank(message = "Appointment reason is required")
        @Size(max = 500, message = "Appointment reason cannot exceed 500 characters")
        String reason

) {
}
