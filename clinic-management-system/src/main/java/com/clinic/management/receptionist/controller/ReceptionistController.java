package com.clinic.management.receptionist.controller;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.receptionist.dto.ReceptionistResponse;
import com.clinic.management.receptionist.service.ReceptionistService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class ReceptionistController {

    private final ReceptionistService receptionistService;
    private final AppointmentRepository appointmentRepository;
    private final PatientService patientService;

    public ReceptionistController(
            ReceptionistService receptionistService,
            AppointmentRepository appointmentRepository,
            PatientService patientService
    ) {
        this.receptionistService = receptionistService;
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
    }

    @GetMapping("/receptionist/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        ReceptionistResponse receptionist = receptionistService
                .getReceptionistByAccount(userDetails.getId());
        long todayAppointmentCount = appointmentRepository
                .findAllByBranchBranchIdAndAppointmentDateOrderByStartTimeAsc(
                        receptionist.branchId(), LocalDate.now()
                ).stream()
                .filter(item -> item.getStatus() == AppointmentStatus.CONFIRMED
                        || item.getStatus() == AppointmentStatus.AWAITING_TEST_RESULTS)
                .count();
        model.addAttribute("receptionist", receptionist);
        model.addAttribute("todayAppointmentCount", todayAppointmentCount);
        model.addAttribute("totalRegisteredPatients", patientService.getAllActivePatients().size());
        return "receptionist/dashboard";
    }

    @GetMapping("/receptionist/profile")
    public String profile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "receptionist",
                receptionistService.getReceptionistByAccount(userDetails.getId())
        );
        return "receptionist/profile";
    }

    @PostMapping("/receptionist/profile/update")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam String fullName,
            @RequestParam String phone,
            RedirectAttributes redirectAttributes
    ) {
        try {
            receptionistService.updateOwnProfile(userDetails.getId(), fullName, phone);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Your profile has been updated successfully."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/receptionist/profile";
    }
}
