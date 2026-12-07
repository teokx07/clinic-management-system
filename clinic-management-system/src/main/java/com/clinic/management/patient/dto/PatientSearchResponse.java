
package com.clinic.management.patient.dto;

public record PatientSearchResponse(
        String fullName,
        String email,
        String phone
) {
}
