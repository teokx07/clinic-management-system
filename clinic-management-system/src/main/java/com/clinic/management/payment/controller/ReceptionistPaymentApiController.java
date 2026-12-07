package com.clinic.management.payment.controller;

import com.clinic.management.payment.dto.CreatePaymentRequest;
import com.clinic.management.payment.dto.PaymentResponse;
import com.clinic.management.payment.service.PaymentService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receptionist/payments")
public class ReceptionistPaymentApiController {

    private final PaymentService paymentService;

    public ReceptionistPaymentApiController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/cash")
    public PaymentResponse processCashPayment(
            @Valid @RequestBody CreatePaymentRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        request.setPaymentMethod(com.clinic.management.common.enums.PaymentMethod.CASH);
        return paymentService.processPayment(request, userDetails.getUserAccount());
    }

    @GetMapping("/bills/{billId}")
    public List<PaymentResponse> getBillPayments(
            @PathVariable Long billId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return paymentService.getPaymentsByBillId(
                billId, userDetails.getUserAccount()
        );
    }
}
