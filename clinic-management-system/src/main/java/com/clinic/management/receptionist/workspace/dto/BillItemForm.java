package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class BillItemForm {

    @NotBlank(message = "Item description is required.")
    @Size(max = 255, message = "Description must not exceed 255 characters.")
    private String description;

    @NotNull(message = "Quantity is required.")
    @Min(value = 1, message = "Quantity must be at least 1.")
    @Max(value = 9999, message = "Quantity must not exceed 9999.")
    private Integer quantity = 1;

    @NotNull(message = "Unit price is required.")
    @DecimalMin(value = "0.01", message = "Unit price must be at least 0.01.")
    @DecimalMax(value = "99999999.99", message = "Unit price is too large.")
    @Digits(integer = 8, fraction = 2, message = "Unit price may have at most 2 decimal places.")
    private BigDecimal unitPrice;

    /** Optional: id of a completed clinical test (medical_record_tests) being charged. */
    private Long medicalRecordTestId;

    public Long getMedicalRecordTestId() { return medicalRecordTestId; }
    public void setMedicalRecordTestId(Long v) { this.medicalRecordTestId = v; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}
