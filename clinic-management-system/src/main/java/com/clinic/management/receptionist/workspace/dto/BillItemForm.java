package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.common.enums.BillItemType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class BillItemForm {

    @NotNull(message = "Item type is required.")
    private BillItemType itemType = BillItemType.CONSULTATION;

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

    private Long orderedTestId;

    public BillItemType getItemType() { return itemType; }
    public void setItemType(BillItemType itemType) { this.itemType = itemType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public Long getOrderedTestId() { return orderedTestId; }
    public void setOrderedTestId(Long orderedTestId) { this.orderedTestId = orderedTestId; }
}