
package com.clinic.management.doctor.dto;

public record DoctorRequest(
        Long userAccountId,
        Long branchId,
        String fullName,
        String phone,
        String qualification,
        String specialisation
) {
}
