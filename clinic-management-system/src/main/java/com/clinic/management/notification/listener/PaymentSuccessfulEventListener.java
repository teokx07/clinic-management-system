
package com.clinic.management.notification.listener;

import com.clinic.management.notification.event.PaymentSuccessfulEvent;
import com.clinic.management.notification.service.EmailRetryService;
import com.clinic.management.notification.service.EmailService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentSuccessfulEventListener {

    private final EmailService emailService;
    private final EmailRetryService emailRetryService;

    public PaymentSuccessfulEventListener(
            EmailService emailService,
            EmailRetryService emailRetryService
    ) {
        this.emailService = emailService;
        this.emailRetryService = emailRetryService;
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentSuccessful(
            PaymentSuccessfulEvent event
    ) {
        emailRetryService.execute(() ->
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
                )
        );
    }
}
