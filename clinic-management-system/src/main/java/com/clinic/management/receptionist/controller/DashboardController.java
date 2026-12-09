package com.clinic.management.receptionist.controller;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.receptionist.workspace.repository.MedicalInventoryRepository;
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
    private final MedicalInventoryRepository inventory;

    public DashboardController(AppointmentRepository appointments, BillRepository bills,
                               RescheduleRequestRepository reschedules, MedicalInventoryRepository inventory) {
        this.appointments = appointments;
        this.bills = bills;
        this.reschedules = reschedules;
        this.inventory = inventory;
    }

    @GetMapping({"/receptionist", "/receptionist/dashboard"})
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("todayAppointments",
                appointments.searchForReceptionist(0, 0, 0, 0, true, null, today, today).size());
        model.addAttribute("pendingReschedules",
                reschedules.search(0, false, RescheduleStatus.PENDING).size());
        model.addAttribute("unpaidBills",
                bills.countByPaymentStatus(BillStatus.UNPAID));
        model.addAttribute("lowStock",
                inventory.search("", 0, 1, "", 1, 0, today, today.plusDays(30)).size());
        return "receptionist/dashboard";
    }
}
