
package com.clinic.management.patient.dto;

import com.clinic.management.common.enums.Gender;

import java.time.LocalDate;

public record PatientProfileUpdateRequest(
        String fullName,
        String phone,
        LocalDate dateOfBirth,
        Gender gender,
        String address,
        boolean emailNotificationsEnabled
) {
}
