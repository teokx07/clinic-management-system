package com.clinic.management.medication.controller;

import com.clinic.management.medication.dto.MedicationResponse;
import com.clinic.management.medication.service.MedicationService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/medications")
public class DoctorMedicationController {

    private final MedicationService medicationService;

    public DoctorMedicationController(MedicationService medicationService) {
        this.medicationService = medicationService;
    }

    @GetMapping
    public List<MedicationResponse> getActiveMedications(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicationService.getActiveMedicationsForDoctor(
                userDetails.getUserAccount()
        );
    }
}
