package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.PaymentSuccessfulEvent;
import com.clinic.management.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentSuccessfulEventListener {

    private final EmailService emailService;

    public PaymentSuccessfulEventListener(
            EmailService emailService
    ) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentSuccessful(
            PaymentSuccessfulEvent event
    ) {
        emailService.sendPaymentSuccessfulEmail(
                event.recipientEmail(),
                event.patientName(),
                event.billNumber(),
                event.branchName(),
                event.paymentMethod(),
                event.amount(),
                event.paymentReference(),
                event.receiptNumber(),
                event.paidAt()
        );
    }
}