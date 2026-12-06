
package com.clinic.management.payment.entity;

import com.clinic.management.billing.entity.Bill;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.PaymentMethod;
import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {

    public Payment(
            Bill bill,
            Branch branch,
            PaymentMethod paymentMethod,
            BigDecimal amount,
            Receptionist processedByReceptionist
    ) {
        this.bill = bill;
        this.branch = branch;
        this.paymentMethod = paymentMethod;
        this.amount = amount;
        this.processedByReceptionist = processedByReceptionist;
        this.paymentStatus = PaymentStatus.PENDING;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Long paymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Column(name = "receipt_number", unique = true, length = 50)
    private String receiptNumber;

    @Column(name = "successful_bill_id",
            insertable = false, updatable = false)
    private Long successfulBillId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by_receptionist_id")
    private Receptionist processedByReceptionist;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Payment() {
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Bill getBill() {
        return bill;
    }

    public void setBill(Bill bill) {
        this.bill = bill;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public Long getSuccessfulBillId() {
        return successfulBillId;
    }

    public Receptionist getProcessedByReceptionist() {
        return processedByReceptionist;
    }

    public void setProcessedByReceptionist(
            Receptionist processedByReceptionist) {
        this.processedByReceptionist = processedByReceptionist;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
