
package com.clinic.management.patient.dto;

import com.clinic.management.common.enums.Gender;

import java.time.LocalDate;

public record PatientResponse(
        Long patientId,
        String fullName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        Gender gender,
        String address,
        boolean emailNotificationsEnabled,
        boolean active,
        boolean hasOnlineAccount
) {
}
