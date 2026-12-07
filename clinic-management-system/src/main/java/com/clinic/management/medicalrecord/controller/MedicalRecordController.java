package com.clinic.management.medicalrecord.controller;

import com.clinic.management.medicalrecord.service.MedicalRecordService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @GetMapping("/patient/medical-records")
    public String viewMedicalRecords(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "medicalRecords",
                medicalRecordService.getMyMedicalRecords(userDetails.getUserAccount())
        );
        return "patient/medical-records";
    }
}
