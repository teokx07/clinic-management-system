package com.clinic.management.medication.dto;

import java.math.BigDecimal;

public record MedicationResponse(
        Long medicationId,
        String medicationName,
        String description,
        String unit,
        BigDecimal standardPrice,
        boolean active
) {
}
