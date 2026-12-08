
package com.clinic.management.prescription.controller;

import com.clinic.management.prescription.dto.DispensingRecordResponse;
import com.clinic.management.prescription.service.DispensingService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receptionist/dispensing-history")
public class DispensingHistoryController {

    private final DispensingService dispensingService;

    public DispensingHistoryController(
            DispensingService dispensingService
    ) {
        this.dispensingService = dispensingService;
    }

    @PostMapping("/prescriptions/{prescriptionId}/dispense")
    public List<DispensingRecordResponse> dispensePrescription(
            @PathVariable Long prescriptionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return dispensingService.dispensePrescription(
                prescriptionId,
                userDetails.getUserAccount()
        );
    }

    @GetMapping
    public List<DispensingRecordResponse> getBranchHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return dispensingService.getBranchDispensingHistory(
                userDetails.getUserAccount()
        );
    }

    @GetMapping("/prescription-items/{prescriptionItemId}")
    public List<DispensingRecordResponse> getItemHistory(
            @PathVariable Long prescriptionItemId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return dispensingService.getPrescriptionItemDispensingHistory(
                prescriptionItemId,
                userDetails.getUserAccount()
        );
    }
}
