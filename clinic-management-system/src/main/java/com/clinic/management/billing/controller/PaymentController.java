
package com.clinic.management.billing.controller;

import com.clinic.management.payment.dto.CreatePaymentRequest;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.payment.entity.Payment;
import com.clinic.management.payment.service.PaymentService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/patient/bills/{billId}/payment")
    public String showPaymentPage(
            @PathVariable Long billId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Bill bill = paymentService.getBillForPayment(
                    userDetails.getId(),
                    billId
            );

            model.addAttribute("bill", bill);
            model.addAttribute("paymentRequest", new CreatePaymentRequest());

            return "patient/payment";

        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/patient/bills";
        }
    }

    @PostMapping("/patient/bills/{billId}/pay")
    public String submitPayment(
            @PathVariable Long billId,
            @ModelAttribute CreatePaymentRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            Payment payment = paymentService.submitPayment(
                    userDetails.getId(),
                    billId,
                    request
            );

            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Payment successful! Your bill has been paid."
                );
            } else if (payment.getStatus() == PaymentStatus.FAILED) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Payment failed: " + payment.getNotes()
                );
            } else {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Your payment is still being processed. Please check again later."
                );
            }

        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        return "redirect:/patient/bills";
    }

    @GetMapping("/patient/payments/{paymentId}/receipt")
    public String viewReceipt(
            @PathVariable Long paymentId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Payment payment = paymentService.getSuccessfulPayment(
                    userDetails.getId(),
                    paymentId
            );

            model.addAttribute("payment", payment);

            return "patient/receipt";

        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/patient/bills";
        }
    }
}
