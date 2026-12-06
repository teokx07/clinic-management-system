
package com.clinic.management.account.controller;

import com.clinic.management.account.dto.EmailChangeRequest;
import com.clinic.management.account.service.EmailChangeService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EmailChangeController {

    private final EmailChangeService emailChangeService;

    public EmailChangeController(
            EmailChangeService emailChangeService
    ) {
        this.emailChangeService = emailChangeService;
    }

    @GetMapping("/patient/account/email-change")
    public String showEmailChangePage(Model model) {

        if (!model.containsAttribute("emailChangeRequest")) {
            model.addAttribute(
                    "emailChangeRequest",
                    new EmailChangeRequest()
            );
        }

        return "patient/account/email-change";
    }

    @PostMapping("/patient/account/email-change")
    public String requestEmailChange(
            @Valid @ModelAttribute("emailChangeRequest")
            EmailChangeRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (authentication == null
                || !(authentication.getPrincipal()
                instanceof CustomUserDetails userDetails)) {
            return "redirect:/login/patient";
        }

        boolean isPatient = userDetails.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_PATIENT")
                );

        if (!isPatient) {
            return "redirect:/access-denied";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute(
                    "message",
                    "Please enter a valid email address."
            );

            return "patient/account/email-change";
        }

        try {
            emailChangeService.requestEmailChange(
                    userDetails.getUserAccountId(),
                    request.getNewEmail()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "A verification link has been sent to your new email address."
            );

            return "redirect:/patient/account/email-change";

        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute(
                    "message",
                    exception.getMessage()
            );

            return "patient/account/email-change";
        }
    }

    @GetMapping("/verify-email-change")
    public String verifyEmailChange(
            @RequestParam(required = false) String token,
            Model model
    ) {
        boolean success = false;
        String message;

        if (token == null || token.isBlank()) {
            message = "The email verification link is missing or invalid.";
        } else {
            try {
                emailChangeService.verifyEmailChange(token);

                success = true;
                message = "Your email address has been successfully updated.";

            } catch (IllegalArgumentException | IllegalStateException exception) {
                message = "The verification link is invalid, expired, or no longer available.";
            }
        }

        model.addAttribute("success", success);
        model.addAttribute("message", message);

        return "auth/email-change-result";
    }
}
