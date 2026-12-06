
package com.clinic.management.account.controller;

import com.clinic.management.account.service.EmailVerificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class EmailVerificationController {

    private final EmailVerificationService emailVerificationService;

    public EmailVerificationController(
            EmailVerificationService emailVerificationService
    ) {
        this.emailVerificationService = emailVerificationService;
    }

    @GetMapping("/verify-email")
    public String verifyEmail(
            @RequestParam(required = false) String token,
            Model model
    ) {
        boolean success = false;
        String message;

        try {
            emailVerificationService.verifyPatientEmail(token);

            success = true;
            message = "Your email has been verified successfully. You can now log in.";

        } catch (IllegalArgumentException | IllegalStateException exception) {

            message = "The verification link is invalid, expired, or no longer available.";
        }

        model.addAttribute("message", message);
        model.addAttribute("success", success);

        return "auth/email-verification-result";
    }
}
