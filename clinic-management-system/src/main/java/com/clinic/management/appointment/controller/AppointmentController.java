package com.clinic.management.appointment.controller;

import com.clinic.management.appointment.dto.AppointmentRescheduleRequest;
import com.clinic.management.appointment.dto.AppointmentBookingRequest;
import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentVisitType;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final BranchRepository branchRepository;
    private final PatientService patientService;
    private final DoctorService doctorService;

    public AppointmentController(
            AppointmentService appointmentService,
            BranchRepository branchRepository,
            PatientService patientService,
            DoctorService doctorService
    ) {
        this.appointmentService = appointmentService;
        this.branchRepository = branchRepository;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    @GetMapping("/patient/appointments")
    public String viewAppointments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        Patient patient = getPatient(userDetails);
        List<AppointmentResponse> appointments = appointmentService
                .getPatientAppointments(patient.getPatientId(), userDetails.getUserAccount());
        LocalDateTime now = LocalDateTime.now();

        List<AppointmentResponse> upcoming = appointments.stream()
                .filter(item -> item.appointmentDate() != null && item.startTime() != null)
                .filter(item -> !LocalDateTime.of(item.appointmentDate(), item.startTime()).isBefore(now))
                .filter(item -> item.status() == AppointmentStatus.CONFIRMED
                        || item.status() == AppointmentStatus.AWAITING_TEST_RESULTS)
                .toList();

        model.addAttribute("upcomingAppointments", upcoming);
        model.addAttribute("visitTypes", AppointmentVisitType.values());
        model.addAttribute("pastAppointments", appointments.stream()
                .filter(item -> !upcoming.contains(item)).toList());
        model.addAttribute("currentDateTime", now);
        return "appointment/patient-list";
    }

    @GetMapping("/patient/appointments/book")
    public String showBookingForm(Model model) {
        model.addAttribute("appointmentRequest", new AppointmentBookingRequest(
                null, null, null, AppointmentVisitType.STANDARD,
                com.clinic.management.common.enums.AppointmentType.SCHEDULED, null
        ));
        model.addAttribute("branches", branchRepository.findAll().stream().filter(com.clinic.management.branch.entity.Branch::isActive).toList());
        model.addAttribute("visitTypes", AppointmentVisitType.values());
        return "appointment/patient-booking";
    }

    @GetMapping("/patient/appointments/doctors")
    @ResponseBody
    public List<DoctorResponse> getDoctorsByBranch(
            @RequestParam Long branchId
    ) {
        return doctorService.getDoctorsByBranch(branchId);
    }

    @GetMapping("/patient/appointments/available-times")
    @ResponseBody
    public List<String> getAvailableAppointmentTimes(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam Long branchId,
            @RequestParam Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appointmentDate,
            @RequestParam AppointmentVisitType visitType
    ) {
        return appointmentService.getAvailableAppointmentTimes(
                branchId, doctorId, appointmentDate, visitType,
                userDetails.getUserAccount()
        );
    }

    @PostMapping("/patient/appointments/book")
    public String submitAppointment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("appointmentRequest") AppointmentBookingRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("branches", branchRepository.findAll().stream().filter(com.clinic.management.branch.entity.Branch::isActive).toList());
            model.addAttribute("visitTypes", AppointmentVisitType.values());
            return "appointment/patient-booking";
        }

        try {
            appointmentService.bookAppointmentForPatient(request, userDetails.getUserAccount());
            redirectAttributes.addFlashAttribute("successMessage", "Appointment booked successfully.");
            return "redirect:/patient/appointments";
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("appointment", exception.getMessage());
            model.addAttribute("branches", branchRepository.findAll().stream().filter(com.clinic.management.branch.entity.Branch::isActive).toList());
            model.addAttribute("visitTypes", AppointmentVisitType.values());
            return "appointment/patient-booking";
        }
    }

    @PostMapping("/patient/appointments/{appointmentId}/reschedule")
    public String rescheduleAppointment(
            @PathVariable Long appointmentId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate appointmentDate,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime startTime,
            @RequestParam AppointmentVisitType visitType,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes
    ) {
        try {
            getPatient(userDetails);

            appointmentService.rescheduleAppointment(
                    appointmentId,
                    new AppointmentRescheduleRequest(
                            appointmentDate,
                            startTime,
                            visitType,
                            reason
                    ),
                    userDetails.getUserAccount()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Appointment rescheduled successfully."
            );

        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        return "redirect:/patient/appointments";
    }

    @PostMapping("/patient/appointments/{appointmentId}/cancel")
    public String cancelAppointment(
            @PathVariable Long appointmentId,
            @RequestParam String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes
    ) {
        try {
            appointmentService.cancelAppointment(
                    appointmentId, new com.clinic.management.appointment.dto.AppointmentCancellationRequest(reason), userDetails.getUserAccount()
            );
            redirectAttributes.addFlashAttribute("successMessage", "Appointment cancelled.");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/patient/appointments";
    }

    private Patient getPatient(CustomUserDetails userDetails) {
        if (userDetails == null || userDetails.getUserAccount() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return patientService.getPatientByUserAccountId(userDetails.getId())
                .filter(Patient::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Active patient profile not found."
                ));
    }
}
