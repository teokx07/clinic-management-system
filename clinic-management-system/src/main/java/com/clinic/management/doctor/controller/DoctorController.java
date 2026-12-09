package com.clinic.management.doctor.controller;

import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class DoctorController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorController(
            DoctorService doctorService,
            AppointmentService appointmentService
    ) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/doctor/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        DoctorResponse doctor = doctorService.getDoctorByAccount(userDetails.getId());
        List<AppointmentResponse> appointments = appointmentService
                .getDoctorAppointments(
                        doctor.doctorId(), LocalDate.now(), userDetails.getUserAccount()
                );
        model.addAttribute("doctor", doctor);
        model.addAttribute("todayAppointments", appointments);
        model.addAttribute("todayAppointmentCount", appointments.size());
        model.addAttribute("pendingAppointmentCount", 0L);
        return "doctor/dashboard";
    }

    @GetMapping("/doctor/profile")
    public String profile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "doctor",
                doctorService.getDoctorByAccount(userDetails.getId())
        );
        return "doctor/profile";
    }

    @PostMapping("/doctor/profile/update")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam String fullName,
            @RequestParam String phone,
            RedirectAttributes redirectAttributes
    ) {
        try {
            doctorService.updateOwnProfile(userDetails.getId(), fullName, phone);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Your profile has been updated successfully."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/doctor/profile";
    }

    @GetMapping("/doctor/appointments")
    public String appointments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        DoctorResponse doctor = doctorService.getDoctorByAccount(userDetails.getId());
        List<AppointmentResponse> appointments = appointmentService
                .getDoctorAppointments(
                        doctor.doctorId(), LocalDate.now(), userDetails.getUserAccount()
                );
        model.addAttribute("doctor", doctor);
        model.addAttribute("appointments", appointments);
        LocalDateTime now = LocalDateTime.now();

        boolean canStartConsult = appointments.stream()
                .anyMatch(appointment ->
                        appointment.status() ==
                                com.clinic.management.common.enums.AppointmentStatus.CONFIRMED
                                && now.isBefore(
                                appointment.appointmentDate().atTime(
                                        appointment.endTime()
                                )
                        )
                );

        model.addAttribute("canStartConsult", canStartConsult);
        model.addAttribute("appointmentDate", LocalDate.now());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("now", LocalDateTime.now());
        return "doctor/appointments";
    }
}
