package com.clinic.management.receptionist.workspace.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "rcpt_bill_items")
public class RcptBillItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private RcptBill bill;

    // Optional links (report: BILL_ITEMS.medical_record_test_id / prescription_item_id). Plain ids, no JPA relation.
    @Column(name = "medical_record_test_id")
    private Long medicalRecordTestId;

    @Column(name = "prescription_item_id")
    private Long prescriptionItemId;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public RcptBill getBill() { return bill; }
    public void setBill(RcptBill bill) { this.bill = bill; }
    public Long getMedicalRecordTestId() { return medicalRecordTestId; }
    public void setMedicalRecordTestId(Long v) { this.medicalRecordTestId = v; }
    public Long getPrescriptionItemId() { return prescriptionItemId; }
    public void setPrescriptionItemId(Long v) { this.prescriptionItemId = v; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
