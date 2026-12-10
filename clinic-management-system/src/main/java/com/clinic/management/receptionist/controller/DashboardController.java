package com.clinic.management.receptionist.controller;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.medication.service.MedicationInventoryService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.clinic.management.receptionist.workspace.repository.RescheduleRequestRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class DashboardController {

    private final AppointmentRepository appointments;
    private final BillRepository bills;
    private final RescheduleRequestRepository reschedules;
    private final MedicationInventoryService inventory;

    public DashboardController(AppointmentRepository appointments, BillRepository bills,
                               RescheduleRequestRepository reschedules, MedicationInventoryService inventory) {
        this.appointments = appointments;
        this.bills = bills;
        this.reschedules = reschedules;
        this.inventory = inventory;
    }

    @GetMapping({"/receptionist", "/receptionist/dashboard"})
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("todayAppointments",
                appointments.searchForReceptionist(0, 0, 0, 0, true, null, today, today).size());
        model.addAttribute("pendingReschedules",
                reschedules.search(0, false, RescheduleStatus.PENDING).size());
        model.addAttribute("unpaidBills",
                bills.countByPaymentStatus(BillStatus.UNPAID));
        model.addAttribute("lowStock",
                inventory.getLowStockInventory(user.getUserAccount()).size());
        return "receptionist/dashboard";
    }
}
