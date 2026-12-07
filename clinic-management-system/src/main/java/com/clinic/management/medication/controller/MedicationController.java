package com.clinic.management.medication.controller;

import com.clinic.management.medication.dto.MedicationRequest;
import com.clinic.management.medication.dto.MedicationResponse;
import com.clinic.management.medication.service.MedicationService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receptionist/medications")
public class MedicationController {

    private final MedicationService medicationService;

    public MedicationController(MedicationService medicationService) {
        this.medicationService = medicationService;
    }

    @GetMapping
    public List<MedicationResponse> getMedications(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicationService.getActiveMedications(userDetails.getUserAccount());
    }

    @PostMapping
    public MedicationResponse createMedication(
            @Valid @RequestBody MedicationRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicationService.createMedication(request, userDetails.getUserAccount());
    }

    @PutMapping("/{medicationId}")
    public MedicationResponse updateMedication(
            @PathVariable Long medicationId,
            @Valid @RequestBody MedicationRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicationService.updateMedication(
                medicationId, request, userDetails.getUserAccount()
        );
    }

    @PatchMapping("/{medicationId}/active")
    public MedicationResponse setMedicationActive(
            @PathVariable Long medicationId,
            @RequestParam boolean active,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicationService.setMedicationActive(
                medicationId, active, userDetails.getUserAccount()
        );
    }
}
