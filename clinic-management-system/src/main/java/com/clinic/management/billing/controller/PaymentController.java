
package com.clinic.management.billing.controller;

import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.payment.dto.CreatePaymentRequest;
import com.clinic.management.payment.dto.PaymentResponse;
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
            RedirectAttributes redirectAttributes
    ) {
        try {
            model.addAttribute(
                    "bill",
                    paymentService.getBillForPatient(
                            billId,
                            userDetails.getUserAccount()
                    )
            );

            model.addAttribute(
                    "paymentRequest",
                    new CreatePaymentRequest()
            );

            return "patient/payment";

        } catch (RuntimeException exception) {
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
            RedirectAttributes redirectAttributes
    ) {
        try {
            PaymentResponse payment =
                    paymentService.submitPatientPayment(
                            billId,
                            request,
                            userDetails.getUserAccount()
                    );

            if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Simulated payment successful. Your bill has been updated."
                );

                redirectAttributes.addAttribute(
                        "paymentId",
                        payment.getPaymentId()
                );

                return "redirect:/patient/payments/{paymentId}/receipt";
            }

            if (payment.getPaymentStatus() == PaymentStatus.FAILED) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Simulated payment failed. Your bill balance has not changed."
                );
            } else {
                redirectAttributes.addFlashAttribute(
                        "infoMessage",
                        "Payment is pending."
                );
            }

        } catch (RuntimeException exception) {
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
            RedirectAttributes redirectAttributes
    ) {
        try {
            model.addAttribute(
                    "payment",
                    paymentService.getSuccessfulPaymentForPatient(
                            paymentId,
                            userDetails.getUserAccount()
                    )
            );

            return "patient/receipt";

        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/patient/bills";
        }
    }
}
