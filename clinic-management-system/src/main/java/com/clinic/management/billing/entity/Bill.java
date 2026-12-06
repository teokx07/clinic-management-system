
package com.clinic.management.billing.entity;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bills")
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bill_id")
    private Long billId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "bill_number", nullable = false, unique = true, length = 50)
    private String billNumber;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private BillStatus paymentStatus = BillStatus.UNPAID;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_receptionist_id", nullable = false)
    private Receptionist createdByReceptionist;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    protected Bill() {
    }

    public Bill(
            Appointment appointment,
            Patient patient,
            Branch branch,
            String billNumber,
            BigDecimal totalAmount,
            Receptionist createdByReceptionist
    ) {
        this.appointment = appointment;
        this.patient = patient;
        this.branch = branch;
        this.billNumber = billNumber;
        this.totalAmount = totalAmount;
        this.createdByReceptionist = createdByReceptionist;
        this.paymentStatus = BillStatus.UNPAID;
    }

    public Long getBillId() {
        return billId;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public String getBillNumber() {
        return billNumber;
    }

    public void setBillNumber(String billNumber) {
        this.billNumber = billNumber;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BillStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(BillStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Receptionist getCreatedByReceptionist() {
        return createdByReceptionist;
    }

    public void setCreatedByReceptionist(Receptionist createdByReceptionist) {
        this.createdByReceptionist = createdByReceptionist;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }
}
