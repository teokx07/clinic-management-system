
package com.clinic.management.account.controller;

import com.clinic.management.account.dto.PatientAccountLinkingRequest;
import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.service.AccountTokenService;
import com.clinic.management.account.service.PatientAccountLinkingService;
import com.clinic.management.common.enums.AccountTokenType;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/link-patient-account")
public class PatientAccountLinkingController {

    private final PatientAccountLinkingService linkingService;
    private final AccountTokenService accountTokenService;

    public PatientAccountLinkingController(
            PatientAccountLinkingService linkingService,
            AccountTokenService accountTokenService
    ) {
        this.linkingService = linkingService;
        this.accountTokenService = accountTokenService;
    }

    @GetMapping
    public String showLinkRequestPage(Model model) {
        if (!model.containsAttribute("patientAccountLinkingRequest")) {
            model.addAttribute(
                    "patientAccountLinkingRequest",
                    new PatientAccountLinkingRequest(null)
            );
        }

        return "account/link-patient-account";
    }

    @PostMapping
    public String requestAccountLink(
            @Valid @ModelAttribute("patientAccountLinkingRequest")
            PatientAccountLinkingRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "account/link-patient-account";
        }

        try {
            linkingService.requestLink(request.email());
        } catch (RuntimeException exception) {
            // Keep the response generic to prevent account enumeration.
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "If an eligible patient profile exists for that email, "
                        + "a verification link will be sent."
        );

        return "redirect:/link-patient-account";
    }

    @GetMapping("/verify")
    public String showAccountLinkVerificationPage(
            @RequestParam(required = false) String token,
            Model model
    ) {
        if (token == null || token.isBlank()) {
            model.addAttribute(
                    "errorMessage",
                    "This account-linking link is invalid or has expired."
            );
            return "account/complete-patient-account-link";
        }

        try {
            AccountToken accountToken =
                    accountTokenService.validateToken(
                            token,
                            AccountTokenType.EMAIL_VERIFICATION
                    );

            if (accountToken == null
                    || accountToken.getPatient() == null
                    || accountToken.getUserAccount() != null) {

                model.addAttribute(
                        "errorMessage",
                        "This account-linking link is invalid or has expired."
                );

                return "account/complete-patient-account-link";
            }

            model.addAttribute("token", token);

        } catch (RuntimeException exception) {
            model.addAttribute(
                    "errorMessage",
                    "This account-linking link is invalid or has expired."
            );
        }

        return "account/complete-patient-account-link";
    }

    @PostMapping("/complete")
    public String completeAccountLink(
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String confirmPassword,
            Model model
    ) {
        try {
            linkingService.completeLink(
                    token,
                    password,
                    confirmPassword
            );

            model.addAttribute(
                    "successMessage",
                    "Your patient profile has been successfully linked "
                            + "to your new clinic account. You can now log in."
            );

        } catch (RuntimeException exception) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to complete account linking. "
                            + "The link may be invalid, expired, or already used. "
                            + "Please request a new link if necessary."
            );

            if (token != null && !token.isBlank()) {
                try {
                    AccountToken accountToken =
                            accountTokenService.validateToken(
                                    token,
                                    AccountTokenType.EMAIL_VERIFICATION
                            );

                    if (accountToken.getPatient() != null
                            && accountToken.getUserAccount() == null) {
                        model.addAttribute("token", token);
                    }
                } catch (RuntimeException ignored) {
                    // Do not redisplay an invalid or expired token.
                }
            }
        }

        return "account/complete-patient-account-link";
    }
}
