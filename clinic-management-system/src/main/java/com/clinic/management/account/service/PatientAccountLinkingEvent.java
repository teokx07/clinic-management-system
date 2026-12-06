
package com.clinic.management.account.service;

import java.time.LocalDateTime;

public record PatientAccountLinkingEvent(
        String email,
        String rawToken,
        LocalDateTime expiresAt
) {
}
