package com.clinic.management.receptionist.dto;

public record ReceptionistResponse(
        Long receptionistId,
        Long userAccountId,
        String email,
        Long branchId,
        String branchName,
        String fullName,
        String phone,
        boolean active
) {
}