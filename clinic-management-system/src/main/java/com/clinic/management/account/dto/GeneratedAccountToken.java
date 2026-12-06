
package com.clinic.management.account.dto;

import com.clinic.management.common.enums.AccountTokenType;

import java.time.LocalDateTime;

public record GeneratedAccountToken(
        String rawToken,
        AccountTokenType tokenType,
        LocalDateTime expiresAt
) {
}
