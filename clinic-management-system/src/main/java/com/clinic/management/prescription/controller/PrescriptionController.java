package com.clinic.management.prescription.controller;

import com.clinic.management.prescription.service.PrescriptionService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/patient/prescriptions")
    public String viewPrescriptions(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "prescriptions",
                prescriptionService.getMyPrescriptions(userDetails.getUserAccount())
        );
        return "patient/prescriptions";
    }
}
