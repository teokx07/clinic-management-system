
package com.clinic.management.account.controller;

import com.clinic.management.account.service.PasswordResetRequestService;
import com.clinic.management.account.service.PasswordResetService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordResetController {

    private final PasswordResetRequestService passwordResetRequestService;
    private final PasswordResetService passwordResetService;

    public PasswordResetController(
            PasswordResetRequestService passwordResetRequestService,
            PasswordResetService passwordResetService
    ) {
        this.passwordResetRequestService = passwordResetRequestService;
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String requestPasswordReset(
            @RequestParam(required = false) String email,
            Model model
    ) {
        passwordResetRequestService.requestPasswordReset(email);

        model.addAttribute(
                "message",
                "If an active account exists for that email address, a password reset link will be sent."
        );

        return "auth/forgot-password-result";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(
            @RequestParam(required = false) String token,
            Model model
    ) {
        model.addAttribute("token", token);

        if (token == null || token.isBlank()) {
            model.addAttribute(
                    "message",
                    "The password reset link is invalid or missing."
            );
        }

        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String newPassword,
            @RequestParam(required = false) String confirmPassword,
            Model model
    ) {

        model.addAttribute("token", token);

        if (token == null || token.isBlank()) {
            model.addAttribute(
                    "message",
                    "The password reset link is invalid or missing."
            );

            return "auth/reset-password";
        }

        if (newPassword == null || newPassword.isBlank()) {
            model.addAttribute(
                    "message",
                    "Please enter a new password."
            );

            return "auth/reset-password";
        }

        if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
            model.addAttribute(
                    "message",
                    "Passwords do not match."
            );

            return "auth/reset-password";
        }

        try {
            passwordResetService.resetPassword(
                    token,
                    newPassword
            );

            model.addAttribute(
                    "message",
                    "Your password has been reset successfully. You can now log in."
            );

            return "auth/password-reset-result";

        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute(
                    "message",
                    "The password reset link is invalid or expired, or the new password does not meet the requirements."
            );

            return "auth/reset-password";
        }
    }
}
