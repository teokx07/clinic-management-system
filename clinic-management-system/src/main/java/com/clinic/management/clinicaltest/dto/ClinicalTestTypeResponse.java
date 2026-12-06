
package com.clinic.management.clinicaltest.dto;

import java.math.BigDecimal;

public record ClinicalTestTypeResponse(
        Long clinicalTestTypeId,
        String testName,
        String description,
        BigDecimal standardPrice
) {
}
