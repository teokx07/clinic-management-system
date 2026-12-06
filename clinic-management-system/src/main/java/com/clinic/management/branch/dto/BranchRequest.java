
package com.clinic.management.branch.dto;

import java.math.BigDecimal;

public record BranchRequest(
        String branchName,
        String phone,
        String email,
        String address,
        String city,
        String state,
        String postcode,
        BigDecimal consultationFee
) {
}
