package com.clinic.management.medicalrecord.controller;

import com.clinic.management.medicalrecord.dto.AmendMedicalRecordRequest;
import com.clinic.management.medicalrecord.dto.CreateMedicalRecordRequest;
import com.clinic.management.medicalrecord.dto.MedicalRecordResponse;
import com.clinic.management.medicalrecord.dto.UpdateMedicalRecordRequest;
import com.clinic.management.medicalrecord.service.MedicalRecordService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/medical-records")
public class MedicalRecordApiController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordApiController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @PostMapping
    public MedicalRecordResponse createMedicalRecord(
            @Valid @RequestBody CreateMedicalRecordRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.createMedicalRecord(
                request, userDetails.getUserAccount()
        );
    }

    @PutMapping("/{medicalRecordId}/draft")
    public MedicalRecordResponse updateDraft(
            @PathVariable Long medicalRecordId,
            @RequestBody UpdateMedicalRecordRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.updateDraftMedicalRecord(
                medicalRecordId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{medicalRecordId}/finalize")
    public MedicalRecordResponse finalizeRecord(
            @PathVariable Long medicalRecordId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.finalizeMedicalRecord(
                medicalRecordId, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{medicalRecordId}/no-medication")
    public MedicalRecordResponse confirmNoMedication(
            @PathVariable Long medicalRecordId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.confirmNoMedicationRequired(
                medicalRecordId,
                userDetails.getUserAccount()
        );
    }

    @PostMapping("/{medicalRecordId}/amend")
    public MedicalRecordResponse amendRecord(
            @PathVariable Long medicalRecordId,
            @RequestBody @Valid AmendMedicalRecordRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.amendMedicalRecord(
                medicalRecordId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{medicalRecordId}/void")
    public MedicalRecordResponse voidRecord(
            @PathVariable Long medicalRecordId,
            @RequestParam String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.voidMedicalRecord(
                medicalRecordId, reason, userDetails.getUserAccount()
        );
    }

    @GetMapping("/{medicalRecordId}")
    public MedicalRecordResponse getMedicalRecord(
            @PathVariable Long medicalRecordId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.getMedicalRecord(
                medicalRecordId, userDetails.getUserAccount()
        );
    }

    @GetMapping("/patients/{patientId}")
    public List<MedicalRecordResponse> getPatientRecords(
            @PathVariable Long patientId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.getPatientMedicalRecords(
                patientId, userDetails.getUserAccount()
        );
    }

    @GetMapping("/appointments/{appointmentId}/versions")
    public List<MedicalRecordResponse> getVersions(
            @PathVariable Long appointmentId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return medicalRecordService.getMedicalRecordVersions(
                appointmentId, userDetails.getUserAccount()
        );
    }
}
