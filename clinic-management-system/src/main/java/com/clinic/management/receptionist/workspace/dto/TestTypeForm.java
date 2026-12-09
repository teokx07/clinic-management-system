package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class TestTypeForm {
    @NotBlank(message = "Test name is required.")
    @Size(max = 150, message = "Test name must not exceed 150 characters.")
    private String testName;

    @Size(max = 2000, message = "Description must not exceed 2000 characters.")
    private String description;

    @NotNull(message = "Standard price is required.")
    @DecimalMin(value = "0.01", message = "Standard price must be at least 0.01.")
    @DecimalMax(value = "99999999.99", message = "Standard price is too large.")
    @Digits(integer = 8, fraction = 2, message = "Price may have at most 2 decimal places.")
    private BigDecimal standardPrice;

    public String getTestName() { return testName; }
    public void setTestName(String v) { this.testName = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public BigDecimal getStandardPrice() { return standardPrice; }
    public void setStandardPrice(BigDecimal v) { this.standardPrice = v; }
}
