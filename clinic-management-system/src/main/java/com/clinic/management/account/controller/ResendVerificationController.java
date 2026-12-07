
package com.clinic.management.account.controller;

import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.account.service.ResendVerificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ResendVerificationController {

    private static final long RESEND_AUTHORIZATION_VALIDITY =
            5 * 60 * 1000L;

    private final ResendVerificationService resendVerificationService;
    private final UserAccountRepository userAccountRepository;

    public ResendVerificationController(
            ResendVerificationService resendVerificationService,
            UserAccountRepository userAccountRepository
    ) {
        this.resendVerificationService = resendVerificationService;
        this.userAccountRepository = userAccountRepository;
    }

    // Standalone resend verification page
    @GetMapping("/resend-verification")
    public String resendVerificationPage() {
        return "auth/resend-verification";
    }

    // Existing standalone resend workflow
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

    // One-click resend after a verified-password login attempt
    @PostMapping("/resend-verification/authorized")
    public String resendVerificationAuthorized(
            HttpServletRequest request,
            Model model
    ) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            model.addAttribute(
                    "message",
                    "Your resend request has expired. Please try logging in again."
            );
            return "auth/resend-verification-result";
        }

        // Retrieve and immediately consume the authorization.
        Object accountIdValue = session.getAttribute(
                "RESEND_VERIFICATION_ACCOUNT_ID"
        );

        Object timestampValue = session.getAttribute(
                "RESEND_VERIFICATION_TIMESTAMP"
        );

        session.removeAttribute("RESEND_VERIFICATION_ACCOUNT_ID");
        session.removeAttribute("RESEND_VERIFICATION_TIMESTAMP");

        // Validate the account ID and authorization timestamp.
        if (!(accountIdValue instanceof Long accountId)
                || !(timestampValue instanceof Long timestamp)) {

            model.addAttribute(
                    "message",
                    "Your resend request is invalid or has expired. Please try logging in again."
            );

            return "auth/resend-verification-result";
        }

        long elapsed = System.currentTimeMillis() - timestamp;

        if (elapsed < 0 || elapsed > RESEND_AUTHORIZATION_VALIDITY) {
            model.addAttribute(
                    "message",
                    "Your resend request has expired. Please try logging in again."
            );

            return "auth/resend-verification-result";
        }

        // Retrieve the account using the server-side account ID.
        var account = userAccountRepository.findById(accountId)
                .orElse(null);

        if (account == null || account.getEmail() == null) {
            model.addAttribute(
                    "message",
                    "Your resend request could not be processed. Please try logging in again."
            );

            return "auth/resend-verification-result";
        }

        // The service rechecks the account's role and active status.
        resendVerificationService.resendVerificationEmail(
                account.getEmail()
        );

        model.addAttribute(
                "message",
                "Your verification email request has been processed. If your account is still eligible, a new verification email will be sent."
        );

        return "auth/resend-verification-result";
    }
}
