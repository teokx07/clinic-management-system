
package com.clinic.management.prescription.dto;

import com.clinic.management.common.enums.DispensingStatus;

import java.time.LocalDateTime;

public class PrescriptionItemResponse {

    private Long prescriptionItemId;
    private Long medicationId;
    private String medicationName;
    private String medicationUnit;
    private String dosage;
    private String frequency;
    private int durationDays;
    private int prescribedQuantity;
    private String instructions;
    private DispensingStatus dispensingStatus;
    private LocalDateTime createdAt;

    public Long getPrescriptionItemId() {
        return prescriptionItemId;
    }

    public void setPrescriptionItemId(Long prescriptionItemId) {
        this.prescriptionItemId = prescriptionItemId;
    }

    public Long getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(Long medicationId) {
        this.medicationId = medicationId;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        this.medicationName = medicationName;
    }

    public String getMedicationUnit() {
        return medicationUnit;
    }

    public void setMedicationUnit(String medicationUnit) {
        this.medicationUnit = medicationUnit;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public int getPrescribedQuantity() {
        return prescribedQuantity;
    }

    public void setPrescribedQuantity(int prescribedQuantity) {
        this.prescribedQuantity = prescribedQuantity;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public DispensingStatus getDispensingStatus() {
        return dispensingStatus;
    }

    public void setDispensingStatus(DispensingStatus dispensingStatus) {
        this.dispensingStatus = dispensingStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
