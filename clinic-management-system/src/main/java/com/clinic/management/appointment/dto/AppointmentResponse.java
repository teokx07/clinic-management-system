
package com.clinic.management.appointment.dto;

import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentType;
import com.clinic.management.common.enums.AppointmentVisitType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentResponse(
        Long appointmentId,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        Long branchId,
        String branchName,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        AppointmentVisitType visitType,
        AppointmentType appointmentType,
        AppointmentStatus status,
        String reason,
        LocalDateTime createdAt
) {
}
