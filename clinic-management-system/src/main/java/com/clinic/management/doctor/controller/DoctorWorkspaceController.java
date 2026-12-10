package com.clinic.management.doctor.controller;

import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        LocalDate today = LocalDate.now();

        DoctorResponse doctor =
                doctorService.getDoctorByAccount(userDetails.getId());

        model.addAttribute("doctor", doctor);
        model.addAttribute("today", today);

        model.addAttribute("appointments",
                appointmentService.getDoctorAppointments(
                                doctor.doctorId(),
                                today,
                                userDetails.getUserAccount()
                        ).stream()
                        .filter(a -> a.status() == AppointmentStatus.CONFIRMED
                                || a.status() == AppointmentStatus.AWAITING_TEST_RESULTS)
                        .toList()
        );

        return "doctor/medical-records";
    }

    @GetMapping("/doctor/prescriptions")
    public String prescriptions(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        LocalDate today = LocalDate.now();

        DoctorResponse doctor =
                doctorService.getDoctorByAccount(userDetails.getId());

        model.addAttribute("doctor", doctor);
        model.addAttribute("today", today);

        model.addAttribute("appointments",
                appointmentService.getDoctorAppointments(
                                doctor.doctorId(),
                                today,
                                userDetails.getUserAccount()
                        ).stream()
                        .filter(a -> a.status() == AppointmentStatus.COMPLETED)
                        .toList()
        );

        return "doctor/prescriptions";
    }
}
