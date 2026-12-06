
package com.clinic.management.appointment.controller;

import com.clinic.management.appointment.dto.AppointmentBookingRequest;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.security.CustomUserDetails;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final BranchRepository branchRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentController(
            AppointmentService appointmentService,
            BranchRepository branchRepository,
            DoctorRepository doctorRepository) {

        this.appointmentService = appointmentService;
        this.branchRepository = branchRepository;
        this.doctorRepository = doctorRepository;
    }

    // Display upcoming and historical patient appointments
    @GetMapping("/patient/appointments")
    public String viewAppointments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        List<Appointment> appointments =
                appointmentService.getPatientAppointments(userDetails.getId());

        LocalDateTime now = LocalDateTime.now();

        List<Appointment> upcomingAppointments = appointments.stream()
                .filter(appointment -> {
                    LocalDateTime appointmentDateTime = LocalDateTime.of(
                            appointment.getAppointmentDate(),
                            appointment.getAppointmentTime()
                    );

                    boolean isFuture = !appointmentDateTime.isBefore(now);

                    boolean isActive =
                            appointment.getStatus() == AppointmentStatus.PENDING
                                    || appointment.getStatus() == AppointmentStatus.CONFIRMED;

                    return isFuture && isActive;
                })
                .toList();

        List<Appointment> pastAppointments = appointments.stream()
                .filter(appointment ->
                        !upcomingAppointments.contains(appointment))
                .toList();

        model.addAttribute("upcomingAppointments", upcomingAppointments);
        model.addAttribute("pastAppointments", pastAppointments);
        model.addAttribute("currentDateTime", now);

        return "appointment/patient-list";
    }

    // Display the appointment booking form
    @GetMapping("/patient/appointments/book")
    public String showBookingForm(Model model) {

        model.addAttribute("appointmentRequest", new AppointmentBookingRequest());
        addBookingOptions(model, null);

        return "appointment/patient-booking";
    }

    // Retrieve active doctors belonging to the selected branch
    @GetMapping("/patient/appointments/doctors")
    @ResponseBody
    public List<DoctorOption> getDoctorsByBranch(
            @RequestParam Long branchId) {

        Branch branch = branchRepository.findById(branchId)
                .filter(item -> Boolean.TRUE.equals(item.getIsActive()))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Branch not found or inactive."
                        ));

        return doctorRepository.findByBranchIdAndIsActiveTrue(branch.getId())
                .stream()
                .map(doctor -> new DoctorOption(
                        doctor.getId(),
                        doctor.getFullName()
                ))
                .toList();
    }

    // Retrieve available appointment times for the logged-in patient
    @GetMapping("/patient/appointments/available-times")
    @ResponseBody
    public List<String> getAvailableAppointmentTimes(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam Long branchId,
            @RequestParam Long doctorId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate appointmentDate,
            @RequestParam VisitType visitType) {

        return appointmentService.getAvailableAppointmentTimes(
                userDetails.getId(),
                branchId,
                doctorId,
                appointmentDate,
                visitType
        );
    }

    // Submit a new appointment request
    @PostMapping("/patient/appointments/book")
    public String submitAppointment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("appointmentRequest")
            AppointmentBookingRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            addBookingOptions(model, request.getBranchId());
            return "appointment/patient-booking";
        }

        try {
            appointmentService.createAppointmentRequest(
                    userDetails.getId(),
                    request
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your appointment request has been submitted successfully."
            );

            return "redirect:/patient/appointments";

        } catch (IllegalArgumentException exception) {

            bindingResult.reject("appointment", exception.getMessage());
            addBookingOptions(model, request.getBranchId());

            return "appointment/patient-booking";
        }
    }

    // Cancel an existing patient appointment
    @PostMapping("/patient/appointments/{appointmentId}/cancel")
    public String cancelAppointment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long appointmentId,
            RedirectAttributes redirectAttributes) {

        try {
            appointmentService.cancelPatientAppointment(
                    userDetails.getId(),
                    appointmentId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your appointment has been cancelled."
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        return "redirect:/patient/appointments";
    }

    // Load active branches and doctors belonging to the selected branch
    private void addBookingOptions(Model model, Long selectedBranchId) {

        model.addAttribute(
                "branches",
                branchRepository.findByIsActiveTrue()
        );

        List<Doctor> doctors = List.of();

        if (selectedBranchId != null) {
            boolean activeBranch = branchRepository.findById(selectedBranchId)
                    .filter(branch ->
                            Boolean.TRUE.equals(branch.getIsActive()))
                    .isPresent();

            if (activeBranch) {
                doctors = doctorRepository
                        .findByBranchIdAndIsActiveTrue(selectedBranchId);
            }
        }

        model.addAttribute("doctors", doctors);
    }

    // Only expose the fields needed by the booking page
    public record DoctorOption(Long id, String fullName) {
    }
}
