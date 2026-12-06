package com.clinic.management.receptionist.dto;

public record ReceptionistRequest(
        Long userAccountId,
        Long branchId,
        String fullName,
        String phone
) {
}