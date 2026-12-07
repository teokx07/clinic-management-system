package com.clinic.management.prescription.controller;

import com.clinic.management.prescription.dto.AmendPrescriptionRequest;
import com.clinic.management.prescription.dto.CreatePrescriptionRequest;
import com.clinic.management.prescription.dto.PrescriptionResponse;
import com.clinic.management.prescription.service.PrescriptionService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/prescriptions")
public class PrescriptionApiController {

    private final PrescriptionService prescriptionService;

    public PrescriptionApiController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping
    public PrescriptionResponse createPrescription(
            @Valid @RequestBody CreatePrescriptionRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return prescriptionService.createPrescription(
                request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{prescriptionId}/amend")
    public PrescriptionResponse amendPrescription(
            @PathVariable Long prescriptionId,
            @Valid @RequestBody AmendPrescriptionRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return prescriptionService.amendPrescription(
                prescriptionId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{prescriptionId}/cancel")
    public PrescriptionResponse cancelPrescription(
            @PathVariable Long prescriptionId,
            @RequestParam String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return prescriptionService.cancelPrescription(
                prescriptionId, reason, userDetails.getUserAccount()
        );
    }

    @GetMapping("/{prescriptionId}")
    public PrescriptionResponse getPrescription(
            @PathVariable Long prescriptionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return prescriptionService.getPrescription(
                prescriptionId, userDetails.getUserAccount()
        );
    }

    @GetMapping("/appointments/{appointmentId}/history")
    public List<PrescriptionResponse> getHistory(
            @PathVariable Long appointmentId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return prescriptionService.getPrescriptionHistory(
                appointmentId, userDetails.getUserAccount()
        );
    }
}
