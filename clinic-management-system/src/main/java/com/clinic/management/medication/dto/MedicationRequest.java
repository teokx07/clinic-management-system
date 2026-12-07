package com.clinic.management.medication.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MedicationRequest(
        @NotBlank @Size(max = 150) String medicationName,
        String description,
        @NotBlank @Size(max = 30) String unit,
        @NotNull @DecimalMin("0.00") BigDecimal standardPrice
) {
}
