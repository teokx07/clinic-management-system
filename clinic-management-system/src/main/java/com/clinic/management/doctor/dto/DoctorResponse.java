
package com.clinic.management.doctor.dto;

public record DoctorResponse(
        Long doctorId,
        Long userAccountId,
        String email,
        Long branchId,
        String branchName,
        String fullName,
        String phone,
        String qualification,
        String specialisation,
        boolean active
) {
}
