
package com.clinic.management.account.service;

import java.time.LocalDateTime;

public record PasswordResetEvent(
        Long userAccountId,
        String email,
        String rawToken,
        LocalDateTime expiresAt
) {
}
