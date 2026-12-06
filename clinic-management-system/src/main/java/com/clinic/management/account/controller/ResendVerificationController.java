
package com.clinic.management.account.controller;

import com.clinic.management.account.service.ResendVerificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ResendVerificationController {

    private final ResendVerificationService resendVerificationService;

    public ResendVerificationController(
            ResendVerificationService resendVerificationService
    ) {
        this.resendVerificationService = resendVerificationService;
    }

    @GetMapping("/resend-verification")
    public String resendVerificationPage() {
        return "auth/resend-verification";
    }

    @PostMapping("/resend-verification")
    public String resendVerification(
            @RequestParam(required = false) String email,
            Model model
    ) {
        resendVerificationService.resendVerificationEmail(
                email == null ? null : email.trim()
        );

        model.addAttribute(
                "message",
                "If an unverified patient account exists for that email address, a verification email will be sent."
        );

        return "auth/resend-verification-result";
    }
}
