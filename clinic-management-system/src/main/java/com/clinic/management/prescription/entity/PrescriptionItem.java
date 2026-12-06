
package com.clinic.management.prescription.entity;

import com.clinic.management.common.enums.DispensingStatus;
import com.clinic.management.medication.entity.Medication;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prescription_item_id")
    private Long prescriptionItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medication_id", nullable = false)
    private Medication medication;

    @Column(name = "dosage", nullable = false, length = 100)
    private String dosage;

    @Column(name = "frequency", nullable = false, length = 100)
    private String frequency;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Column(name = "prescribed_quantity", nullable = false)
    private int prescribedQuantity;

    @Column(name = "instructions", nullable = false, columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "dispensing_status", nullable = false, length = 25)
    private DispensingStatus dispensingStatus = DispensingStatus.NOT_DISPENSED;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected PrescriptionItem() {
    }

    public PrescriptionItem(
            Prescription prescription,
            Medication medication,
            String dosage,
            String frequency,
            int durationDays,
            int prescribedQuantity,
            String instructions
    ) {
        this.prescription = prescription;
        this.medication = medication;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
        this.prescribedQuantity = prescribedQuantity;
        this.instructions = instructions;
        this.dispensingStatus = DispensingStatus.NOT_DISPENSED;
    }

    public Long getPrescriptionItemId() {
        return prescriptionItemId;
    }

    public Prescription getPrescription() {
        return prescription;
    }

    public void setPrescription(Prescription prescription) {
        this.prescription = prescription;
    }

    public Medication getMedication() {
        return medication;
    }

    public void setMedication(Medication medication) {
        this.medication = medication;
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
}
