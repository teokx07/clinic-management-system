package com.clinic.management.receptionist.controller;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.common.enums.AppointmentHistoryAction;
import com.clinic.management.medication.service.MedicationInventoryService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.clinic.management.receptionist.workspace.repository.RcptRescheduleHistoryRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class DashboardController {

    private final AppointmentRepository appointments;
    private final BillRepository bills;
    private final RcptRescheduleHistoryRepository reschedules;
    private final MedicationInventoryService inventory;
    private final com.clinic.management.receptionist.workspace.security.BranchScope scope;

    public DashboardController(AppointmentRepository appointments, BillRepository bills,
                               RcptRescheduleHistoryRepository reschedules, MedicationInventoryService inventory,
                               com.clinic.management.receptionist.workspace.security.BranchScope scope) {
        this.scope = scope;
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
                appointments.searchForReceptionist(0, 0, 0, scope.current() == null ? 0 : scope.current(), true, null,
                        today, today).size());
        model.addAttribute("rescheduledToday",
                reschedules.search(AppointmentHistoryAction.RESCHEDULED, 0).stream()
                        .filter(h -> scope.allows(h.getAppointment().getBranch().getBranchId()))
                        .filter(h -> h.getChangedAt() != null && !h.getChangedAt().isBefore(today.atStartOfDay()))
                        .count());
        model.addAttribute("unpaidBills",
                bills.searchForReceptionist(0L, 0L, 0L, false, BillStatus.UNPAID,
                        java.time.LocalDateTime.of(2000, 1, 1, 0, 0), java.time.LocalDateTime.of(2100, 1, 1, 0, 0))
                        .stream().filter(b -> scope.allows(b.getBranch().getBranchId())).count());
        model.addAttribute("lowStock",
                inventory.getLowStockInventory(user.getUserAccount()).size());
        return "receptionist/dashboard";
    }
}
