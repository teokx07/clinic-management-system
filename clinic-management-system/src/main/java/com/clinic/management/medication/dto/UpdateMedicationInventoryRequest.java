
package com.clinic.management.medication.dto;

import jakarta.validation.constraints.Min;

public class UpdateMedicationInventoryRequest {

    @Min(value = 0, message = "Quantity available cannot be negative")
    private int quantityAvailable;

    @Min(value = 0, message = "Low stock threshold cannot be negative")
    private int lowStockThreshold;

    public int getQuantityAvailable() {
        return quantityAvailable;
    }

    public void setQuantityAvailable(int quantityAvailable) {
        this.quantityAvailable = quantityAvailable;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
