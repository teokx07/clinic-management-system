
package com.clinic.management.medication.dto;

import jakarta.validation.constraints.Min;

public class UpdateMedicationInventoryRequest {

    @Min(value = 0, message = "Quantity available cannot be negative")
    private int quantityAvailable;

    @Min(value = 0, message = "Low stock threshold cannot be negative")
    private int lowStockThreshold;

    private String reason;

    public int getQuantityAvailable() {
        return quantityAvailable;
    }

    public void setQuantityAvailable(int quantityAvailable) {
        this.quantityAvailable = quantityAvailable;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
