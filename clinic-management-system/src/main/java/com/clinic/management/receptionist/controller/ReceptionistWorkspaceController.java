package com.clinic.management.receptionist.controller;

import com.clinic.management.prescription.service.DispensingService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Teammate's pages kept as they are: Medication Dispensing and Dispensing History.
 * (Appointments, Patients, Clinical Tests, Inventory and Billing pages are now in receptionist.workspace.)
 */
@Controller
public class ReceptionistWorkspaceController {

    private final DispensingService dispensingService;

    public ReceptionistWorkspaceController(DispensingService dispensingService) {
        this.dispensingService = dispensingService;
    }

    @GetMapping("/receptionist/dispensing-history")
    public String dispensingHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute("dispensingRecords", dispensingService.getBranchDispensingHistory(
                userDetails.getUserAccount()
        ));

        return "receptionist/dispensing-history";
    }

    @GetMapping("/receptionist/dispensing")
    public String dispensing(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "prescriptions",
                dispensingService.getBranchPrescriptionsForDispensing(
                        userDetails.getUserAccount()
                )
        );

        return "receptionist/dispensing";
    }
}
