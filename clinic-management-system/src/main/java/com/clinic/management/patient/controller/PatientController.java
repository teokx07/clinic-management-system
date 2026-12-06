
package com.clinic.management.patient.controller;

import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.medicalrecord.service.MedicalRecordService;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.service.PrescriptionService;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.service.BillService;
import com.clinic.management.notification.service.NotificationService;
import com.clinic.management.security.CustomUserDetails;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class PatientController {

    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final BillService billService;
    private final NotificationService notificationService;

    public PatientController(
            PatientService patientService,
            AppointmentService appointmentService,
            MedicalRecordService medicalRecordService,
            PrescriptionService prescriptionService,
            BillService billService,
            NotificationService notificationService) {

        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.medicalRecordService = medicalRecordService;
        this.prescriptionService = prescriptionService;
        this.billService = billService;
        this.notificationService = notificationService;
    }

    // Patient dashboard
    @GetMapping("/patient/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Patient patient = patientService
                .getPatientByUserAccountId(userDetails.getId())
                .orElse(null);

        if (patient == null) {
            return "error/access-denied";
        }

        Long userAccountId = userDetails.getId();
        LocalDateTime now = LocalDateTime.now();

        List<Appointment> appointments =
                appointmentService.getPatientAppointments(userAccountId);

        // Only show future appointments that are still active.
        // Expired pending requests are excluded.
        List<Appointment> upcomingAppointments = appointments.stream()
                .filter(appointment -> {
                    if (appointment.getAppointmentDate() == null
                            || appointment.getAppointmentTime() == null) {
                        return false;
                    }

                    LocalDateTime appointmentDateTime = LocalDateTime.of(
                            appointment.getAppointmentDate(),
                            appointment.getAppointmentTime()
                    );

                    if (!appointmentDateTime.isAfter(now)) {
                        return false;
                    }

                    if (appointment.getStatus() == AppointmentStatus.CONFIRMED) {
                        return true;
                    }

                    return appointment.getStatus() == AppointmentStatus.PENDING
                            && (appointment.getReservationExpiresAt() == null
                            || appointment.getReservationExpiresAt().isAfter(now));
                })
                .toList();

        // Only show pending requests whose reservation has not expired.
        List<Appointment> pendingAppointments = appointments.stream()
                .filter(appointment ->
                        appointment.getStatus() == AppointmentStatus.PENDING
                                && (appointment.getReservationExpiresAt() == null
                                || appointment.getReservationExpiresAt().isAfter(now)))
                .toList();

        List<MedicalRecord> medicalRecords =
                medicalRecordService.getPatientMedicalRecords(userAccountId);

        MedicalRecord latestMedicalRecord = medicalRecords.stream()
                .filter(record -> Boolean.TRUE.equals(record.getIsCurrent()))
                .findFirst()
                .orElse(null);

        List<Prescription> prescriptions =
                prescriptionService.getPatientPrescriptions(userAccountId);

        Prescription latestPrescription = prescriptions.stream()
                .findFirst()
                .orElse(null);

        List<Bill> bills =
                billService.getPatientBills(userAccountId);

        long unreadNotificationCount =
                notificationService.getUnreadCount(userAccountId);

        model.addAttribute("patient", patient);
        model.addAttribute("upcomingAppointments", upcomingAppointments);
        model.addAttribute("pendingAppointments", pendingAppointments);
        model.addAttribute("currentDateTime", now);
        model.addAttribute("latestMedicalRecord", latestMedicalRecord);
        model.addAttribute("latestPrescription", latestPrescription);
        model.addAttribute("bills", bills);
        model.addAttribute("unreadNotificationCount", unreadNotificationCount);

        return "patient/dashboard";
    }

    // View own patient profile
    @GetMapping("/patient/profile")
    public String viewProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Patient patient = patientService
                .getPatientByUserAccountId(userDetails.getId())
                .orElse(null);

        if (patient == null) {
            return "error/access-denied";
        }

        model.addAttribute("patient", patient);

        return "patient/profile";
    }

    // Display edit profile form
    @GetMapping("/patient/profile/edit")
    public String editProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Patient patient = patientService
                .getPatientByUserAccountId(userDetails.getId())
                .orElse(null);

        if (patient == null) {
            return "error/access-denied";
        }

        PatientProfileUpdateRequest request =
                new PatientProfileUpdateRequest();

        request.setFullName(patient.getFullName());
        request.setPhone(patient.getPhone());
        request.setDateOfBirth(patient.getDateOfBirth());
        request.setGender(patient.getGender());
        request.setAddress(patient.getAddress());
        request.setEmailNotificationsEnabled(
                Boolean.TRUE.equals(
                        patient.getEmailNotificationsEnabled()
                )
        );

        model.addAttribute("patient", patient);
        model.addAttribute("profileRequest", request);

        return "patient/edit-profile";
    }

    // Process profile updates
    @PostMapping("/patient/profile/edit")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("profileRequest")
            PatientProfileUpdateRequest request,
            BindingResult bindingResult,
            Model model) {

        Patient patient = patientService
                .getPatientByUserAccountId(userDetails.getId())
                .orElse(null);

        if (patient == null) {
            return "error/access-denied";
        }

        model.addAttribute("patient", patient);

        if (bindingResult.hasErrors()) {
            return "patient/edit-profile";
        }

        try {
            patientService.updatePatientProfile(
                    userDetails.getId(),
                    request
            );

            return "redirect:/patient/profile?updated";

        } catch (IllegalArgumentException exception) {

            if ("This phone number is already registered."
                    .equals(exception.getMessage())) {

                bindingResult.rejectValue(
                        "phone",
                        "error.phone",
                        exception.getMessage()
                );

            } else {
                bindingResult.reject(
                        "profile",
                        exception.getMessage()
                );
            }

            return "patient/edit-profile";
        }
    }
}
