
package com.clinic.management.appointment.dto;

import com.clinic.management.common.enums.AppointmentHistoryAction;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentVisitType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentHistoryResponse(
        Long appointmentHistoryId,
        AppointmentHistoryAction actionType,
        AppointmentVisitType oldVisitType,
        AppointmentVisitType newVisitType,
        LocalDate oldAppointmentDate,
        LocalTime oldStartTime,
        LocalDate newAppointmentDate,
        LocalTime newStartTime,
        AppointmentStatus oldStatus,
        AppointmentStatus newStatus,
        String reason,
        Long changedByAccountId,
        String changedByName,
        LocalDateTime changedAt
) {
}
