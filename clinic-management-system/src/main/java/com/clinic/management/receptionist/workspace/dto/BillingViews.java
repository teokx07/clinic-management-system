package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.receptionist.workspace.entity.RcptBill;
import com.clinic.management.receptionist.workspace.entity.RcptBillItem;
import com.clinic.management.receptionist.workspace.entity.RcptPayment;

import java.math.BigDecimal;
import java.util.List;

/** Read-only objects handed to the Thymeleaf pages (plain getters so every template engine can read them). */
public final class BillingViews {

    private BillingViews() {
    }

    /** One row of the bill list. */
    public static class BillSummary {
        private final RcptBill bill;
        private final String patientName;
        private final BigDecimal paid;
        private final BigDecimal balance;

        public BillSummary(RcptBill bill, String patientName, BigDecimal paid, BigDecimal balance) {
            this.bill = bill;
            this.patientName = patientName;
            this.paid = paid;
            this.balance = balance;
        }

        public RcptBill getBill() { return bill; }
        public String getPatientName() { return patientName; }
        public BigDecimal getPaid() { return paid; }
        public BigDecimal getBalance() { return balance; }
    }

    /** Everything the bill detail page needs. */
    public static class BillDetail {
        private final RcptBill bill;
        private final String patientName;
        private final List<RcptBillItem> items;
        private final List<RcptPayment> payments;
        private final BigDecimal paid;
        private final BigDecimal balance;
        private final boolean editable;

        public BillDetail(RcptBill bill, String patientName, List<RcptBillItem> items, List<RcptPayment> payments,
                          BigDecimal paid, BigDecimal balance, boolean editable) {
            this.bill = bill;
            this.patientName = patientName;
            this.items = items;
            this.payments = payments;
            this.paid = paid;
            this.balance = balance;
            this.editable = editable;
        }

        public RcptBill getBill() { return bill; }
        public String getPatientName() { return patientName; }
        public List<RcptBillItem> getItems() { return items; }
        public List<RcptPayment> getPayments() { return payments; }
        public BigDecimal getPaid() { return paid; }
        public BigDecimal getBalance() { return balance; }
        public boolean isEditable() { return editable; }
    }

    /** One row of the payment history. */
    public static class PaymentView {
        private final RcptPayment payment;
        private final Long billId;
        private final Long patientId;
        private final String patientName;

        public PaymentView(RcptPayment payment, Long billId, Long patientId, String patientName) {
            this.payment = payment;
            this.billId = billId;
            this.patientId = patientId;
            this.patientName = patientName;
        }

        public RcptPayment getPayment() { return payment; }
        public Long getBillId() { return billId; }
        public Long getPatientId() { return patientId; }
        public String getPatientName() { return patientName; }
    }

    /** Data for the printable receipt. */
    public static class Receipt {
        private final RcptPayment payment;
        private final BillDetail detail;

        public Receipt(RcptPayment payment, BillDetail detail) {
            this.payment = payment;
            this.detail = detail;
        }

        public RcptPayment getPayment() { return payment; }
        public BillDetail getDetail() { return detail; }
    }
}
