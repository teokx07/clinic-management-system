
package com.clinic.management.patient.controller;

import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.medicalrecord.dto.MedicalRecordResponse;
import com.clinic.management.medicalrecord.service.MedicalRecordService;
import com.clinic.management.notification.service.NotificationService;
import com.clinic.management.billing.service.BillService;
import com.clinic.management.prescription.service.PrescriptionService;
import com.clinic.management.patient.dto.PatientProfileUpdateRequest;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.security.CustomUserDetails;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class PatientController {

    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final NotificationService notificationService;
    private final BillService billService;
    private final PrescriptionService prescriptionService;

    public PatientController(
            PatientService patientService,
            AppointmentService appointmentService,
            MedicalRecordService medicalRecordService,
            NotificationService notificationService,
            BillService billService,
            PrescriptionService prescriptionService
    ) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.medicalRecordService = medicalRecordService;
        this.notificationService = notificationService;
        this.billService = billService;
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/patient/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        Patient patient = getAuthenticatedPatient(userDetails);

        if (patient == null) {
            return "error/access-denied";
        }

        LocalDateTime now = LocalDateTime.now();

        List<AppointmentResponse> appointments =
                appointmentService.getPatientAppointments(
                        patient.getPatientId(),
                        userDetails.getUserAccount()
                );

        List<AppointmentResponse> upcomingAppointments =
                appointments.stream()
                        .filter(appointment ->
                                appointment.appointmentDate() != null
                                        && appointment.startTime() != null
                        )
                        .filter(appointment -> {
                            LocalDateTime appointmentDateTime =
                                    LocalDateTime.of(
                                            appointment.appointmentDate(),
                                            appointment.startTime()
                                    );

                            return appointmentDateTime.isAfter(now)
                                    && (
                                    appointment.status()
                                            == AppointmentStatus.CONFIRMED
                                            || appointment.status()
                                            == AppointmentStatus.AWAITING_TEST_RESULTS
                            );
                        })
                        .toList();

        List<MedicalRecordResponse> medicalRecords =
                medicalRecordService.getMyMedicalRecords(
                        userDetails.getUserAccount()
                );

        MedicalRecordResponse latestMedicalRecord =
                medicalRecords.isEmpty()
                        ? null
                        : medicalRecords.get(0);

        long unreadNotificationCount =
                notificationService.getMyUnreadNotificationCount(
                        userDetails.getUserAccount()
                );

        model.addAttribute("patient", patient);
        model.addAttribute(
                "upcomingAppointments",
                upcomingAppointments
        );
        model.addAttribute("pendingAppointments", List.of());
        model.addAttribute("currentDateTime", now);
        model.addAttribute("medicalRecords", medicalRecords);
        model.addAttribute(
                "latestMedicalRecord",
                latestMedicalRecord
        );
        List<com.clinic.management.prescription.dto.PrescriptionResponse> prescriptions =
                prescriptionService.getMyPrescriptions(userDetails.getUserAccount());
        model.addAttribute(
                "latestPrescription",
                prescriptions.isEmpty() ? null : prescriptions.get(0)
        );
        model.addAttribute(
                "bills",
                billService.getMyBills(userDetails.getUserAccount())
        );
        model.addAttribute(
                "unreadNotificationCount",
                unreadNotificationCount
        );

        return "patient/dashboard";
    }

    @GetMapping("/patient/profile")
    public String viewProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        Patient patient = getAuthenticatedPatient(userDetails);

        if (patient == null) {
            return "error/access-denied";
        }

        model.addAttribute("patient", patient);

        return "patient/profile";
    }

    @GetMapping("/patient/profile/edit")
    public String editProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        Patient patient = getAuthenticatedPatient(userDetails);

        if (patient == null) {
            return "error/access-denied";
        }

        PatientProfileUpdateRequest request =
                new PatientProfileUpdateRequest(
                        patient.getFullName(),
                        patient.getPhone(),
                        patient.getDateOfBirth(),
                        patient.getGender(),
                        patient.getAddress(),
                        patient.isEmailNotificationsEnabled()
                );

        model.addAttribute("patient", patient);
        model.addAttribute("profileRequest", request);

        return "patient/edit-profile";
    }

    @PostMapping("/patient/profile/edit")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("profileRequest")
            PatientProfileUpdateRequest request,
            BindingResult bindingResult,
            Model model
    ) {
        Patient patient = getAuthenticatedPatient(userDetails);

        if (patient == null) {
            return "error/access-denied";
        }

        model.addAttribute("patient", patient);

        if (bindingResult.hasErrors()) {
            return "patient/edit-profile";
        }

        try {
            patientService.updatePatientProfile(
                    patient.getPatientId(),
                    request
            );

            return "redirect:/patient/profile?updated";

        } catch (IllegalArgumentException exception) {
            bindingResult.reject(
                    "profile",
                    exception.getMessage()
            );

            return "patient/edit-profile";
        }
    }

    private Patient getAuthenticatedPatient(
            CustomUserDetails userDetails
    ) {
        if (userDetails == null
                || userDetails.getUserAccount() == null) {
            return null;
        }

        return patientService
                .getPatientByUserAccountId(
                        userDetails.getUserAccountId()
                )
                .filter(Patient::isActive)
                .orElse(null);
    }
}
