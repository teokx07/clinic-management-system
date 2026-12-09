package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BillForm {

    @NotNull(message = "Patient ID is required.")
    @Positive(message = "Patient ID must be a positive number.")
    private Long patientId;

    // A bill belongs to a consultation, so the appointment is required.
    @NotNull(message = "Appointment ID is required (bills are created after a consultation).")
    @Positive(message = "Appointment ID must be a positive number.")
    private Long appointmentId;

    @Positive(message = "Medical record ID must be a positive number.")
    private Long medicalRecordId;

    @NotNull(message = "Discount is required (enter 0 for no discount).")
    @DecimalMin(value = "0.00", message = "Discount cannot be negative.")
    @DecimalMax(value = "99999999.99", message = "Discount is too large.")
    @Digits(integer = 8, fraction = 2, message = "Discount may have at most 2 decimal places.")
    private BigDecimal discount = BigDecimal.ZERO;

    @Size(max = 500, message = "Notes must not exceed 500 characters.")
    private String notes;

    @Valid
    @NotEmpty(message = "Add at least one bill item.")
    private List<BillItemForm> items = new ArrayList<>();

    public BillForm() {
        items.add(new BillItemForm());
    }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
    public Long getMedicalRecordId() { return medicalRecordId; }
    public void setMedicalRecordId(Long medicalRecordId) { this.medicalRecordId = medicalRecordId; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<BillItemForm> getItems() { return items; }
    public void setItems(List<BillItemForm> items) { this.items = items; }
}
