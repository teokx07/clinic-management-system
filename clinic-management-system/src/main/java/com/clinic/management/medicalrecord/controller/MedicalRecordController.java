package com.clinic.management.medicalrecord.controller;

import com.clinic.management.security.CustomUserDetails;
import com.clinic.management.medicalrecord.service.MedicalRecordService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(
            MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    // Display the logged-in patient's medical history.
    @GetMapping("/patient/medical-records")
    public String viewMedicalRecords(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        model.addAttribute(
                "medicalRecords",
                medicalRecordService.getPatientMedicalRecords(
                        userDetails.getId()
                )
        );

        return "patient/medical-records";
    }
}