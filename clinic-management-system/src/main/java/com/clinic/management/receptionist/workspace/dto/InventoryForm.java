package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

public class InventoryForm {
    @NotNull(message = "Select a branch.")
    @Positive(message = "Select a branch.")
    private Long branchId;

    @NotBlank(message = "Item name is required.")
    @Size(max = 150, message = "Item name must not exceed 150 characters.")
    private String itemName;

    @NotBlank(message = "Category is required.")
    @Size(max = 100, message = "Category must not exceed 100 characters.")
    private String itemCategory;

    @Size(max = 2000, message = "Description must not exceed 2000 characters.")
    private String description;

    @NotBlank(message = "Unit is required (e.g. box, bottle, piece).")
    @Size(max = 30, message = "Unit must not exceed 30 characters.")
    private String unit;

    @NotNull(message = "Quantity in stock is required.")
    @Min(value = 0, message = "Quantity cannot be negative.")
    @Max(value = 1000000, message = "Quantity is too large.")
    private Integer quantityInStock = 0;

    @NotNull(message = "Reorder level is required.")
    @Min(value = 0, message = "Reorder level cannot be negative.")
    @Max(value = 1000000, message = "Reorder level is too large.")
    private Integer reorderLevel = 0;

    @NotNull(message = "Unit cost is required.")
    @DecimalMin(value = "0.00", message = "Unit cost cannot be negative.")
    @DecimalMax(value = "99999999.99", message = "Unit cost is too large.")
    @Digits(integer = 8, fraction = 2, message = "Unit cost may have at most 2 decimal places.")
    private BigDecimal unitCost;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiryDate;

    public Long getBranchId() { return branchId; }
    public void setBranchId(Long v) { this.branchId = v; }
    public String getItemName() { return itemName; }
    public void setItemName(String v) { this.itemName = v; }
    public String getItemCategory() { return itemCategory; }
    public void setItemCategory(String v) { this.itemCategory = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public String getUnit() { return unit; }
    public void setUnit(String v) { this.unit = v; }
    public Integer getQuantityInStock() { return quantityInStock; }
    public void setQuantityInStock(Integer v) { this.quantityInStock = v; }
    public Integer getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(Integer v) { this.reorderLevel = v; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal v) { this.unitCost = v; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate v) { this.expiryDate = v; }
}
