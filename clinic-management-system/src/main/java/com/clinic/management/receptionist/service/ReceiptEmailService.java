package com.clinic.management.receptionist.service;

import com.clinic.management.billing.entity.BillItem;
import com.clinic.management.receptionist.dto.BillingViews.Receipt;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class ReceiptEmailService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final JavaMailSender mailSender;
    private final BillingService billingService;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    public ReceiptEmailService(JavaMailSender mailSender, BillingService billingService) {
        this.mailSender = mailSender;
        this.billingService = billingService;
    }

    public String sendReceipt(Long paymentId) {
        Receipt receipt = billingService.getReceipt(paymentId);
        String to = receipt.getDetail().getBill().getPatient().getEmail();
        if (to == null || to.isBlank()) {
            throw new BusinessRuleException("This patient has no email address on record, so the receipt cannot be emailed.");
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            throw new BusinessRuleException("Email is not configured (MAIL_USERNAME / MAIL_PASSWORD are missing).");
        }
        String receiptNo = receipt.getPayment().getReceiptNumber() != null
                ? receipt.getPayment().getReceiptNumber()
                : String.format("RCP-%06d", paymentId);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("Payment receipt " + receiptNo + " - Clinic Appointment and Health Management System");
        message.setText(buildBody(receipt, receiptNo));
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            throw new BusinessRuleException("The email could not be sent (" + root.getMessage()
                    + "). Check the Gmail account settings and try again.");
        }
        return to;
    }

    private String buildBody(Receipt r, String receiptNo) {
        LocalDateTime paidTime = r.getPayment().getPaidAt() != null
                ? r.getPayment().getPaidAt()
                : r.getPayment().getCreatedAt();
        StringBuilder sb = new StringBuilder();
        sb.append("Dear ").append(r.getDetail().getPatientName()).append(",\n\n");
        sb.append("Thank you for your payment. Here is your official receipt.\n\n");
        sb.append("Receipt no : ").append(receiptNo).append('\n');
        sb.append("Date       : ").append(paidTime.format(DATE)).append('\n');
        sb.append("Bill no    : ").append(r.getDetail().getBill().getBillNumber())
          .append(" (#").append(r.getDetail().getBill().getBillId()).append(")\n\n");
        sb.append("Items\n-----\n");
        for (BillItem i : r.getDetail().getItems()) {
            sb.append(String.format("%s  x%d  @ RM %s  =  RM %s%n", i.getDescription(), i.getQuantity(),
                    money(i.getUnitPrice()), money(i.getSubtotal())));
        }
        sb.append('\n');
        sb.append("Subtotal          : RM ").append(money(r.getDetail().getDetails().getSubtotal())).append('\n');
        sb.append("Discount          : RM ").append(money(r.getDetail().getDetails().getDiscount())).append('\n');
        sb.append("Bill total        : RM ").append(money(r.getDetail().getBill().getTotalAmount())).append("\n\n");
        sb.append("Payment method   : ").append(r.getPayment().getPaymentMethod().name()).append('\n');
        if (r.getPayment().getPaymentReference() != null) {
            sb.append("Reference        : ").append(r.getPayment().getPaymentReference()).append('\n');
        }
        sb.append("Amount paid      : RM ").append(money(r.getPayment().getAmount())).append('\n');
        sb.append("Total paid so far: RM ").append(money(r.getDetail().getPaid())).append('\n');
        sb.append("Balance due      : RM ").append(money(r.getDetail().getBalance())).append("\n\n");
        sb.append("Your bill is fully paid.\n");
        sb.append("\nThis is an automatically generated email. Please do not reply.\n");
        return sb.toString();
    }

    private static String money(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}
