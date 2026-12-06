
package com.clinic.management.account.dto;

import com.clinic.management.common.enums.UserRole;

import java.time.LocalDateTime;

public record AccountResponse(
        Long userAccountId,
        String email,
        UserRole role,
        boolean active,
        int failedLoginAttempts,
        LocalDateTime lockedUntil
) {
}
