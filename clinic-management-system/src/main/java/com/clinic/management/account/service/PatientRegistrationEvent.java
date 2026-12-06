
package com.clinic.management.account.service;

import java.time.LocalDateTime;

public record PatientRegistrationEvent(
        Long userAccountId,
        String email,
        String rawToken,
        LocalDateTime expiresAt
) {
}
