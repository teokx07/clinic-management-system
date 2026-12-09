package com.clinic.management.receptionist.dto;

import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.entity.BillItem;
import com.clinic.management.payment.entity.Payment;
import com.clinic.management.receptionist.entity.RcptBillDetails;

import java.math.BigDecimal;
import java.util.List;

public final class BillingViews {

    private BillingViews() {
    }

    public static class BillSummary {
        private final Bill bill;
        private final String patientName;
        private final BigDecimal paid;
        private final BigDecimal balance;

        public BillSummary(Bill bill, String patientName, BigDecimal paid, BigDecimal balance) {
            this.bill = bill;
            this.patientName = patientName;
            this.paid = paid;
            this.balance = balance;
        }

        public Bill getBill() { return bill; }
        public String getPatientName() { return patientName; }
        public BigDecimal getPaid() { return paid; }
        public BigDecimal getBalance() { return balance; }
    }

    public static class BillDetail {
        private final Bill bill;
        private final RcptBillDetails details;
        private final String patientName;
        private final List<BillItem> items;
        private final List<Payment> payments;
        private final BigDecimal paid;
        private final BigDecimal balance;
        private final boolean editable;

        public BillDetail(Bill bill, RcptBillDetails details, String patientName,
                          List<BillItem> items, List<Payment> payments,
                          BigDecimal paid, BigDecimal balance, boolean editable) {
            this.bill = bill;
            this.details = details;
            this.patientName = patientName;
            this.items = items;
            this.payments = payments;
            this.paid = paid;
            this.balance = balance;
            this.editable = editable;
        }

        public Bill getBill() { return bill; }
        public RcptBillDetails getDetails() { return details; }
        public String getPatientName() { return patientName; }
        public List<BillItem> getItems() { return items; }
        public List<Payment> getPayments() { return payments; }
        public BigDecimal getPaid() { return paid; }
        public BigDecimal getBalance() { return balance; }
        public boolean isEditable() { return editable; }
    }

    public static class PaymentView {
        private final Payment payment;
        private final Long billId;
        private final String billNumber;
        private final Long patientId;
        private final String patientName;

        public PaymentView(Payment payment, Long billId, String billNumber, Long patientId, String patientName) {
            this.payment = payment;
            this.billId = billId;
            this.billNumber = billNumber;
            this.patientId = patientId;
            this.patientName = patientName;
        }

        public Payment getPayment() { return payment; }
        public Long getBillId() { return billId; }
        public String getBillNumber() { return billNumber; }
        public Long getPatientId() { return patientId; }
        public String getPatientName() { return patientName; }
    }

    public static class Receipt {
        private final Payment payment;
        private final BillDetail detail;

        public Receipt(Payment payment, BillDetail detail) {
            this.payment = payment;
            this.detail = detail;
        }

        public Payment getPayment() { return payment; }
        public BillDetail getDetail() { return detail; }
    }
}
