package com.clinic.management.doctor.controller;

import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class DoctorWorkspaceController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorWorkspaceController(
            DoctorService doctorService,
            AppointmentService appointmentService
    ) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/doctor/medical-records")
    public String medicalRecords(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        DoctorResponse doctor = doctorService.getDoctorByAccount(userDetails.getId());
        model.addAttribute("doctor", doctor);
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("appointments", appointmentService.getDoctorAppointments(
                doctor.doctorId(), selectedDate, userDetails.getUserAccount()
        ));
        return "doctor/medical-records";
    }

    @GetMapping("/doctor/prescriptions")
    public String prescriptions(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        DoctorResponse doctor = doctorService.getDoctorByAccount(userDetails.getId());
        model.addAttribute("doctor", doctor);
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("appointments", appointmentService.getDoctorAppointments(
                doctor.doctorId(), selectedDate, userDetails.getUserAccount()
        ));
        return "doctor/prescriptions";
    }
}
