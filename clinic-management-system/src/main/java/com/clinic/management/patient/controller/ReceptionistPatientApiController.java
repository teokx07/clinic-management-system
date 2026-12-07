package com.clinic.management.patient.controller;

import com.clinic.management.patient.dto.PatientRequest;
import com.clinic.management.patient.dto.PatientResponse;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receptionist/patients")
public class ReceptionistPatientApiController {

    private final PatientService patientService;

    public ReceptionistPatientApiController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    public List<PatientResponse> searchPatients(
            @RequestParam String name,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        requireReceptionist(userDetails);
        return patientService.searchPatients(name);
    }

    @PostMapping("/walk-in")
    public PatientResponse registerWalkInPatient(
            @Valid @RequestBody PatientRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return patientService.registerWalkInPatient(
                request, userDetails.getUserAccount()
        );
    }

    private void requireReceptionist(CustomUserDetails userDetails) {
        if (userDetails == null || userDetails.getUserAccount() == null
                || userDetails.getUserAccount().getRole()
                != com.clinic.management.common.enums.UserRole.RECEPTIONIST) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "Receptionist access is required."
            );
        }
    }
}
