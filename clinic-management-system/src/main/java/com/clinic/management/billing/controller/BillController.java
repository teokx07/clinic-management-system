package com.clinic.management.billing.controller;

import com.clinic.management.billing.service.BillService;
import com.clinic.management.payment.service.PaymentService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BillController {

    private final BillService billService;
    private final PaymentService paymentService;

    public BillController(BillService billService, PaymentService paymentService) {
        this.billService = billService;
        this.paymentService = paymentService;
    }

    @GetMapping("/patient/bills")
    public String viewBills(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute("bills", billService.getMyBills(userDetails.getUserAccount()));
        model.addAttribute("payments", paymentService.getMyPayments(userDetails.getUserAccount()));
        return "patient/bills";
    }
}
