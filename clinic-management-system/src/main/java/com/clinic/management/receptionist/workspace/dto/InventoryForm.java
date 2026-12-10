package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Add / edit a stock batch (real table medication_inventory).
 * When "newMedication" is ticked, the medication name / unit / price are used to create the medicine first.
 */
public class InventoryForm {

    private boolean newMedication;

    private Long medicationId;

    @Size(max = 150, message = "Medicine name must not exceed 150 characters.")
    private String medicationName;

    @Size(max = 30, message = "Unit must not exceed 30 characters.")
    private String unit;

    @DecimalMin(value = "0.00", message = "Price cannot be negative.")
    @DecimalMax(value = "99999999.99", message = "Price is too large.")
    @Digits(integer = 8, fraction = 2, message = "Price may have at most 2 decimal places.")
    private BigDecimal standardPrice;

    @Size(max = 2000, message = "Description must not exceed 2000 characters.")
    private String description;

    @Size(max = 100, message = "Batch number must not exceed 100 characters.")
    private String batchNumber;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiryDate;

    @NotNull(message = "Quantity is required.")
    @Min(value = 0, message = "Quantity cannot be negative.")
    @Max(value = 1000000, message = "Quantity is too large.")
    private Integer quantityAvailable = 0;

    @NotNull(message = "Low stock threshold is required.")
    @Min(value = 0, message = "Low stock threshold cannot be negative.")
    @Max(value = 1000000, message = "Low stock threshold is too large.")
    private Integer lowStockThreshold = 0;

    @Size(max = 255, message = "Reason must not exceed 255 characters.")
    private String reason;

    public boolean isNewMedication() { return newMedication; }
    public void setNewMedication(boolean newMedication) { this.newMedication = newMedication; }
    public Long getMedicationId() { return medicationId; }
    public void setMedicationId(Long medicationId) { this.medicationId = medicationId; }
    public String getMedicationName() { return medicationName; }
    public void setMedicationName(String medicationName) { this.medicationName = medicationName; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getStandardPrice() { return standardPrice; }
    public void setStandardPrice(BigDecimal standardPrice) { this.standardPrice = standardPrice; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public Integer getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(Integer quantityAvailable) { this.quantityAvailable = quantityAvailable; }
    public Integer getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(Integer lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
