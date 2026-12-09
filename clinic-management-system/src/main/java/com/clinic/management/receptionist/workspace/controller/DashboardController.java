package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.entity.BillStatus;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.receptionist.workspace.repository.RcptAppointmentRepository;
import com.clinic.management.receptionist.workspace.repository.RcptBillRepository;
import com.clinic.management.receptionist.workspace.repository.MedicalInventoryRepository;
import com.clinic.management.receptionist.workspace.repository.RescheduleRequestRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Receptionist home page: today's numbers and shortcuts. */
@Controller
public class DashboardController {

    private final RcptAppointmentRepository appointments;
    private final RcptBillRepository bills;
    private final RescheduleRequestRepository reschedules;
    private final MedicalInventoryRepository inventory;

    public DashboardController(RcptAppointmentRepository appointments, RcptBillRepository bills,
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
                appointments.search(0, 0, 0, 0, true, null, today, today).size());
        model.addAttribute("pendingReschedules",
                reschedules.search(0, false, RescheduleStatus.PENDING).size());
        model.addAttribute("unpaidBills",
                bills.search(0, 0, 0, false, BillStatus.UNPAID,
                        LocalDateTime.of(2000, 1, 1, 0, 0), LocalDateTime.now().plusDays(1)).size());
        model.addAttribute("lowStock",
                inventory.search("", 0, 1, "", 1, 0, today, today.plusDays(30)).size());
        return "receptionist/dashboard";
    }
}
