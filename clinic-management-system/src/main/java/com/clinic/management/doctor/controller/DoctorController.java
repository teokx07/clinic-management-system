
package com.clinic.management.doctor.controller;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class DoctorController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorController(
            DoctorService doctorService,
            AppointmentService appointmentService) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/doctor/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Doctor doctor = doctorService.getDoctorByUserAccountId(
                userDetails.getId()
        );

        List<Appointment> todayAppointments =
                doctorService.getTodayAppointments(doctor.getId());

        long pendingAppointmentCount =
                doctorService.getPendingAppointmentCount(doctor.getId());

        model.addAttribute("doctor", doctor);
        model.addAttribute("todayAppointments", todayAppointments);
        model.addAttribute("todayAppointmentCount", todayAppointments.size());
        model.addAttribute("pendingAppointmentCount", pendingAppointmentCount);

        return "doctor/dashboard";
    }

    @GetMapping("/doctor/profile")
    public String profile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Doctor doctor = doctorService.getDoctorByUserAccountId(
                userDetails.getId()
        );

        model.addAttribute("doctor", doctor);

        return "doctor/profile";
    }

    @PostMapping("/doctor/profile/update")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam String fullName,
            @RequestParam(required = false) String phone,
            RedirectAttributes redirectAttributes) {

        try {
            doctorService.updateDoctorProfile(
                    userDetails.getId(),
                    fullName,
                    phone
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your profile has been updated successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/doctor/profile";
    }

    // Display appointments assigned to the logged-in doctor
    @GetMapping("/doctor/appointments")
    public String appointments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Doctor doctor = doctorService.getDoctorByUserAccountId(
                userDetails.getId()
        );

        List<Appointment> appointments =
                appointmentService.getDoctorAppointments(userDetails.getId());

        model.addAttribute("doctor", doctor);
        model.addAttribute("appointments", appointments);

        return "doctor/appointments";
    }

    // Approve a pending appointment request
    @PostMapping("/doctor/appointments/{appointmentId}/approve")
    public String approveAppointment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long appointmentId,
            RedirectAttributes redirectAttributes) {

        try {
            appointmentService.approveDoctorAppointment(
                    userDetails.getId(),
                    appointmentId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Appointment approved successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/doctor/appointments";
    }

    // Reject a pending appointment request
    @PostMapping("/doctor/appointments/{appointmentId}/reject")
    public String rejectAppointment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long appointmentId,
            RedirectAttributes redirectAttributes) {

        try {
            appointmentService.rejectDoctorAppointment(
                    userDetails.getId(),
                    appointmentId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Appointment rejected successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/doctor/appointments";
    }
}
