
package com.clinic.management.doctor.controller;

import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.dto.DoctorScheduleRequest;
import com.clinic.management.doctor.service.DoctorScheduleService;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DoctorScheduleController {

    private final DoctorScheduleService doctorScheduleService;
    private final DoctorService doctorService;

    public DoctorScheduleController(
            DoctorScheduleService doctorScheduleService,
            DoctorService doctorService
    ) {
        this.doctorScheduleService = doctorScheduleService;
        this.doctorService = doctorService;
    }

    @GetMapping("/doctor/schedule")
    public String schedule(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        DoctorResponse doctor =
                doctorService.getDoctorByAccount(userDetails.getId());

        model.addAttribute("doctor", doctor);
        model.addAttribute(
                "schedules",
                doctorScheduleService.getMySchedules(doctor.doctorId())
        );
        model.addAttribute("scheduleRequest", new DoctorScheduleRequest(
                doctor.doctorId(),
                null,
                null,
                null,
                null,
                null
        ));
        model.addAttribute("daysOfWeek", ClinicDayOfWeek.values());

        return "doctor/schedule";
    }

    @PostMapping("/doctor/schedule/create")
    public String createSchedule(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @ModelAttribute("scheduleRequest") DoctorScheduleRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            DoctorResponse doctor =
                    doctorService.getDoctorByAccount(userDetails.getId());

            doctorScheduleService.createMySchedule(
                    doctor.doctorId(), request
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your schedule has been added successfully."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", exception.getMessage()
            );
        }

        return "redirect:/doctor/schedule";
    }

    @PostMapping("/doctor/schedule/{scheduleId}/update")
    public String updateSchedule(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleId,
            @ModelAttribute("scheduleRequest") DoctorScheduleRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            DoctorResponse doctor =
                    doctorService.getDoctorByAccount(userDetails.getId());

            doctorScheduleService.updateMySchedule(
                    doctor.doctorId(), scheduleId, request
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your schedule has been updated successfully."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", exception.getMessage()
            );
        }

        return "redirect:/doctor/schedule";
    }

    @PostMapping("/doctor/schedule/{scheduleId}/deactivate")
    public String deactivateSchedule(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            DoctorResponse doctor =
                    doctorService.getDoctorByAccount(userDetails.getId());

            doctorScheduleService.deactivateMySchedule(
                    doctor.doctorId(), scheduleId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your schedule has been deactivated."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", exception.getMessage()
            );
        }

        return "redirect:/doctor/schedule";
    }

    @PostMapping("/doctor/schedule/{scheduleId}/reactivate")
    public String reactivateSchedule(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            DoctorResponse doctor =
                    doctorService.getDoctorByAccount(userDetails.getId());

            doctorScheduleService.reactivateMySchedule(
                    doctor.doctorId(), scheduleId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your schedule has been reactivated."
            );
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", exception.getMessage()
            );
        }

        return "redirect:/doctor/schedule";
    }
}
