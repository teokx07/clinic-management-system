package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.BillingViews.Receipt;
import com.clinic.management.receptionist.workspace.entity.RcptBillItem;
import com.clinic.management.receptionist.workspace.integration.PatientDirectory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * Additional function (Billing & Payment): e-mail the payment receipt to the patient through Gmail SMTP.
 * Settings come from application.properties (spring.mail.*, MAIL_USERNAME / MAIL_PASSWORD environment variables).
 */
@Service
public class ReceiptEmailService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final JavaMailSender mailSender;
    private final BillingService billingService;
    private final PatientDirectory patientDirectory;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    public ReceiptEmailService(JavaMailSender mailSender, BillingService billingService,
                               PatientDirectory patientDirectory) {
        this.mailSender = mailSender;
        this.billingService = billingService;
        this.patientDirectory = patientDirectory;
    }

    /** Sends the receipt of a SUCCESSFUL payment to the patient's e-mail. Returns the address it was sent to. */
    public String sendReceipt(Long paymentId) {
        Receipt receipt = billingService.getReceipt(paymentId); // 404 when the payment is not successful
        Long patientId = receipt.getDetail().getBill().getPatientId();
        String to = patientDirectory.emailOf(patientId);
        if (to == null) {
            throw new BusinessRuleException("This patient has no email address on record, so the receipt cannot be emailed.");
        }
        if (fromAddress == null || fromAddress.isBlank()) {
            throw new BusinessRuleException("Email is not configured (MAIL_USERNAME / MAIL_PASSWORD are missing).");
        }
        String receiptNo = receiptNumber(paymentId);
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

    public static String receiptNumber(Long paymentId) {
        return String.format("RCP-%06d", paymentId);
    }

    private String buildBody(Receipt r, String receiptNo) {
        StringBuilder sb = new StringBuilder();
        sb.append("Dear ").append(r.getDetail().getPatientName()).append(",\n\n");
        sb.append("Thank you for your payment. Here is your official receipt.\n\n");
        sb.append("Receipt no : ").append(receiptNo).append('\n');
        sb.append("Date       : ").append(r.getPayment().getPaymentDate().format(DATE)).append('\n');
        sb.append("Bill no    : #").append(r.getDetail().getBill().getId()).append("\n\n");
        sb.append("Items\n-----\n");
        for (RcptBillItem i : r.getDetail().getItems()) {
            sb.append(String.format("%s  x%d  @ RM %s  =  RM %s%n", i.getDescription(), i.getQuantity(),
                    money(i.getUnitPrice()), money(i.getAmount())));
        }
        sb.append('\n');
        sb.append("Subtotal          : RM ").append(money(r.getDetail().getBill().getSubtotal())).append('\n');
        sb.append("Discount          : RM ").append(money(r.getDetail().getBill().getDiscount())).append('\n');
        sb.append("Bill total        : RM ").append(money(r.getDetail().getBill().getTotalAmount())).append("\n\n");
        sb.append("Payment method   : ").append(r.getPayment().getPaymentMethod().getLabel()).append('\n');
        if (r.getPayment().getTransactionReference() != null) {
            sb.append("Reference        : ").append(r.getPayment().getTransactionReference()).append('\n');
        }
        sb.append("Amount paid      : RM ").append(money(r.getPayment().getAmount())).append('\n');
        sb.append("Total paid so far: RM ").append(money(r.getDetail().getPaid())).append('\n');
        sb.append("Balance due      : RM ").append(money(r.getDetail().getBalance())).append("\n\n");
        sb.append(r.getDetail().getBalance().signum() == 0 ? "Your bill is fully paid.\n" : "Part payment - a balance remains on your bill.\n");
        sb.append("\nThis is an automatically generated email. Please do not reply.\n");
        return sb.toString();
    }

    private static String money(BigDecimal v) {
        return String.format("%,.2f", v);
    }
}
