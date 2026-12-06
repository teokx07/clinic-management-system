package com.clinic.management.doctor.dto;

import com.clinic.management.common.enums.ClinicDayOfWeek;

import java.time.LocalDate;
import java.time.LocalTime;

public record DoctorScheduleResponse(
        Long scheduleId,
        Long doctorId,
        String doctorName,
        ClinicDayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        LocalDate effectiveFrom,
        LocalDate effectiveUntil,
        boolean active
) {
}