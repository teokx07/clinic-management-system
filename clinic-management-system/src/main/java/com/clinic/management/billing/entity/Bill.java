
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

    @Column(name = "paid_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "outstanding_balance", nullable = false, precision = 10, scale = 2)
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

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

    public Bill() {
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
        this.paidAmount = BigDecimal.ZERO;
        this.outstandingBalance = totalAmount;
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
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Bill total cannot be negative.");
        }
        this.totalAmount = totalAmount;
        this.outstandingBalance = totalAmount.subtract(paidAmount);
        updatePaymentStatus();
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public BigDecimal getOutstandingBalance() {
        return outstandingBalance;
    }

    public void applyPayment(BigDecimal amount, LocalDateTime paymentTime) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.compareTo(outstandingBalance) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero and cannot exceed the outstanding balance."
            );
        }
        paidAmount = paidAmount.add(amount);
        outstandingBalance = totalAmount.subtract(paidAmount);
        updatePaymentStatus();
        if (paymentStatus == BillStatus.PAID) {
            paidAt = paymentTime;
        }
    }

    private void updatePaymentStatus() {
        if (outstandingBalance.compareTo(BigDecimal.ZERO) == 0) {
            paymentStatus = BillStatus.PAID;
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            paymentStatus = BillStatus.PARTIALLY_PAID;
        } else {
            paymentStatus = BillStatus.UNPAID;
        }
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
