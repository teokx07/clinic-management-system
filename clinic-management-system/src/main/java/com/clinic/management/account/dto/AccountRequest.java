
package com.clinic.management.account.dto;

import com.clinic.management.common.enums.UserRole;

public record AccountRequest(
        String email,
        String password,
        UserRole role
) {
}
