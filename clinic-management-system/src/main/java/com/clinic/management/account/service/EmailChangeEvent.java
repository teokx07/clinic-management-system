
package com.clinic.management.account.service;

import java.time.LocalDateTime;

public record EmailChangeEvent(
        Long userAccountId,
        String newEmail,
        String rawToken,
        LocalDateTime expiresAt
) {
}
