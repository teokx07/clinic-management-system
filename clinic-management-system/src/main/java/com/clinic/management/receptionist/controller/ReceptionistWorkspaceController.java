package com.clinic.management.receptionist.controller;

import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.billing.service.BillService;
import com.clinic.management.clinicaltest.service.OrderedTestService;
import com.clinic.management.medication.service.MedicationInventoryService;
import com.clinic.management.medication.service.MedicationService;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.prescription.service.DispensingService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class ReceptionistWorkspaceController {

    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final OrderedTestService orderedTestService;
    private final MedicationService medicationService;
    private final MedicationInventoryService inventoryService;
    private final DispensingService dispensingService;
    private final BillService billService;

    public ReceptionistWorkspaceController(
            AppointmentService appointmentService,
            PatientService patientService,
            OrderedTestService orderedTestService,
            MedicationService medicationService,
            MedicationInventoryService inventoryService,
            DispensingService dispensingService,
            BillService billService
    ) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.orderedTestService = orderedTestService;
        this.medicationService = medicationService;
        this.inventoryService = inventoryService;
        this.dispensingService = dispensingService;
        this.billService = billService;
    }

    @GetMapping("/receptionist/appointments")
    public String appointments(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("appointments", appointmentService.getBranchAppointments(
                selectedDate, userDetails.getUserAccount()
        ));
        return "receptionist/appointments";
    }

    @GetMapping("/receptionist/patients")
    public String patients(Model model) {
        model.addAttribute("patients", patientService.getAllActivePatients());
        return "receptionist/patients";
    }

    @GetMapping("/receptionist/clinical-tests")
    public String clinicalTests(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute("clinicalTests", orderedTestService.getBranchTests(
                userDetails.getUserAccount()
        ));
        return "receptionist/clinical-tests";
    }

    @GetMapping("/receptionist/inventory")
    public String inventory(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        var actor = userDetails.getUserAccount();
        model.addAttribute("medications", medicationService.getActiveMedications(actor));
        model.addAttribute("inventory", inventoryService.getBranchInventory(actor));
        model.addAttribute("lowStock", inventoryService.getLowStockInventory(actor));
        model.addAttribute("expired", inventoryService.getExpiredInventory(actor));
        model.addAttribute("expiring", inventoryService.getExpiringInventory(actor));
        model.addAttribute("stockMovements", inventoryService.getBranchStockMovementHistory(actor));
        return "receptionist/inventory";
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

    @GetMapping("/receptionist/billing")
    public String billing(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute("bills", billService.getBranchBills(userDetails.getUserAccount()));
        return "receptionist/billing";
    }
}
