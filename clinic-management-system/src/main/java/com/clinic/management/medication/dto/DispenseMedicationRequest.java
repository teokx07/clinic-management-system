
package com.clinic.management.medication.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class DispenseMedicationRequest {

    @NotNull(message = "Prescription item ID is required")
    private Long prescriptionItemId;

    @Min(value = 1, message = "Quantity dispensed must be at least 1")
    private int quantityDispensed;

    public Long getPrescriptionItemId() {
        return prescriptionItemId;
    }

    public void setPrescriptionItemId(Long prescriptionItemId) {
        this.prescriptionItemId = prescriptionItemId;
    }

    public int getQuantityDispensed() {
        return quantityDispensed;
    }

    public void setQuantityDispensed(int quantityDispensed) {
        this.quantityDispensed = quantityDispensed;
    }
}
