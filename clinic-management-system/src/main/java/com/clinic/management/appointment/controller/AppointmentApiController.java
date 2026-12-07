package com.clinic.management.appointment.controller;

import com.clinic.management.appointment.dto.AppointmentBookingRequest;
import com.clinic.management.appointment.dto.AppointmentCancellationRequest;
import com.clinic.management.appointment.dto.AppointmentRescheduleRequest;
import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AppointmentApiController {

    private final AppointmentService appointmentService;

    public AppointmentApiController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/patient/appointments")
    public AppointmentResponse bookPatientAppointment(
            @Valid @RequestBody AppointmentBookingRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.bookAppointmentForPatient(
                request, userDetails.getUserAccount()
        );
    }

    @PutMapping("/patient/appointments/{appointmentId}")
    public AppointmentResponse reschedulePatientAppointment(
            @PathVariable Long appointmentId,
            @Valid @RequestBody AppointmentRescheduleRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.rescheduleAppointment(
                appointmentId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/patient/appointments/{appointmentId}/cancel")
    public AppointmentResponse cancelPatientAppointment(
            @PathVariable Long appointmentId,
            @Valid @RequestBody AppointmentCancellationRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.cancelAppointment(
                appointmentId, request, userDetails.getUserAccount()
        );
    }

    @GetMapping("/receptionist/appointments")
    public java.util.List<AppointmentResponse> getBranchAppointments(
            @RequestParam java.time.LocalDate date,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.getBranchAppointments(
                date, userDetails.getUserAccount()
        );
    }

    @PostMapping("/receptionist/patients/{patientId}/appointments")
    public AppointmentResponse bookForPatient(
            @PathVariable Long patientId,
            @Valid @RequestBody AppointmentBookingRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.bookAppointmentForReceptionist(
                patientId, request, userDetails.getUserAccount()
        );
    }

    @PutMapping("/receptionist/appointments/{appointmentId}")
    public AppointmentResponse rescheduleForPatient(
            @PathVariable Long appointmentId,
            @Valid @RequestBody AppointmentRescheduleRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.rescheduleAppointment(
                appointmentId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/receptionist/appointments/{appointmentId}/cancel")
    public AppointmentResponse cancelForPatient(
            @PathVariable Long appointmentId,
            @Valid @RequestBody AppointmentCancellationRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.cancelAppointment(
                appointmentId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/receptionist/appointments/{appointmentId}/no-show")
    public AppointmentResponse markNoShow(
            @PathVariable Long appointmentId,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return appointmentService.updateAppointmentStatus(
                appointmentId, AppointmentStatus.NO_SHOW,
                reason, userDetails.getUserAccount()
        );
    }
}
