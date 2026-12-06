package com.clinic.management.prescription.entity;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.medication.entity.MedicationInventory;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "dispensing_records")
public class DispensingRecord {

    public DispensingRecord(
            PrescriptionItem prescriptionItem,
            MedicationInventory inventory,
            Branch branch,
            Receptionist receptionist,
            int quantityDispensed
    ) {
        this.prescriptionItem = prescriptionItem;
        this.inventory = inventory;
        this.branch = branch;
        this.receptionist = receptionist;
        this.quantityDispensed = quantityDispensed;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dispensing_record_id")
    private Long dispensingRecordId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_item_id", nullable = false)
    private PrescriptionItem prescriptionItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_id", nullable = false)
    private MedicationInventory inventory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receptionist_id", nullable = false)
    private Receptionist receptionist;

    @Column(name = "quantity_dispensed", nullable = false)
    private int quantityDispensed;

    @Column(name = "dispensed_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime dispensedAt;

    protected DispensingRecord() {
    }

    public Long getDispensingRecordId() {
        return dispensingRecordId;
    }

    public PrescriptionItem getPrescriptionItem() {
        return prescriptionItem;
    }

    public void setPrescriptionItem(PrescriptionItem prescriptionItem) {
        this.prescriptionItem = prescriptionItem;
    }

    public MedicationInventory getInventory() {
        return inventory;
    }

    public void setInventory(MedicationInventory inventory) {
        this.inventory = inventory;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public Receptionist getReceptionist() {
        return receptionist;
    }

    public void setReceptionist(Receptionist receptionist) {
        this.receptionist = receptionist;
    }

    public int getQuantityDispensed() {
        return quantityDispensed;
    }

    public void setQuantityDispensed(int quantityDispensed) {
        this.quantityDispensed = quantityDispensed;
    }

    public LocalDateTime getDispensedAt() {
        return dispensedAt;
    }
}