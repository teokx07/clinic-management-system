package com.clinic.management.notification.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentSuccessfulEvent(
        String recipientEmail,
        String patientName,
        String billNumber,
        String branchName,
        String paymentMethod,
        BigDecimal amount,
        String paymentReference,
        String receiptNumber,
        LocalDateTime paidAt
) {
}