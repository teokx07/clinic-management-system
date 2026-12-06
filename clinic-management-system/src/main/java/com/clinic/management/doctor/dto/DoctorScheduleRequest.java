package com.clinic.management.doctor.dto;

import com.clinic.management.common.enums.ClinicDayOfWeek;

import java.time.LocalDate;
import java.time.LocalTime;

public record DoctorScheduleRequest(
        Long doctorId,
        ClinicDayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        LocalDate effectiveFrom,
        LocalDate effectiveUntil
) {
}