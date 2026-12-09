package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.receptionist.workspace.entity.PaymentMethod;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class PaymentForm {

    @NotNull(message = "Payment amount is required.")
    @DecimalMin(value = "0.01", message = "Payment amount must be at least 0.01.")
    @DecimalMax(value = "99999999.99", message = "Payment amount is too large.")
    @Digits(integer = 8, fraction = 2, message = "Payment amount may have at most 2 decimal places.")
    private BigDecimal amount;

    @NotNull(message = "Please select a payment method.")
    private PaymentMethod paymentMethod;

    @Pattern(regexp = "^$|^[A-Za-z0-9-]{4,100}$",
            message = "Transaction reference must be 4-100 letters, digits or hyphens.")
    private String transactionReference;

    @Size(max = 255, message = "Notes must not exceed 255 characters.")
    private String notes;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
