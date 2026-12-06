
package com.clinic.management.account.controller;

import com.clinic.management.account.dto.RegistrationRequest;
import com.clinic.management.account.service.RegistrationService;
import com.clinic.management.patient.entity.Patient;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Locale;

@Controller
public class PatientRegistrationController {

    private final RegistrationService registrationService;

    public PatientRegistrationController(
            RegistrationService registrationService
    ) {
        this.registrationService = registrationService;
    }

    @GetMapping("/login/patient")
    public String patientLogin() {
        return "auth/patient-login";
    }

    @GetMapping("/login/doctor")
    public String doctorLogin() {
        return "auth/doctor-login";
    }

    @GetMapping("/login/receptionist")
    public String receptionistLogin() {
        return "auth/receptionist-login";
    }

    @GetMapping("/register")
    public String register(Model model) {

        model.addAttribute(
                "registrationRequest",
                new RegistrationRequest()
        );

        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegistration(
            @Valid @ModelAttribute("registrationRequest")
            RegistrationRequest request,
            BindingResult bindingResult,
            Model model
    ) {

        if (request.getPassword() == null
                || !request.getPassword().equals(
                request.getConfirmPassword()
        )) {

            bindingResult.rejectValue(
                    "confirmPassword",
                    "error.confirmPassword",
                    "Passwords do not match."
            );
        }

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        Patient patient = new Patient();

        patient.setFullName(request.getFullName().trim());

        patient.setEmail(
                request.getEmail().trim().toLowerCase(Locale.ROOT)
        );

        patient.setPhone(request.getPhone().trim());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setAddress(request.getAddress());

        patient.setEmailNotificationsEnabled(
                request.isEmailNotification()
        );

        try {

            registrationService.registerPatient(
                    patient,
                    request.getPassword()
            );

            return "redirect:/login/patient?registered";

        } catch (IllegalArgumentException exception) {

            String errorMessage = exception.getMessage();

            if ("This phone number is already registered."
                    .equals(errorMessage)) {

                bindingResult.rejectValue(
                        "phone",
                        "error.phone",
                        errorMessage
                );

            } else if (errorMessage != null
                    && (errorMessage.contains("email address")
                    || errorMessage.contains("email"))) {

                bindingResult.rejectValue(
                        "email",
                        "error.email",
                        errorMessage
                );

            } else {

                bindingResult.reject(
                        "registration.error",
                        errorMessage != null
                                ? errorMessage
                                : "Registration could not be completed."
                );
            }

            return "auth/register";
        }
    }
}
