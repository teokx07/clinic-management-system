
package com.clinic.management.patient.controller;

import com.clinic.management.common.enums.UserRole;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.service.PatientService;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.receptionist.dto.ReceptionistResponse;
import com.clinic.management.receptionist.service.ReceptionistService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class PatientPageModelAdvice {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final ReceptionistService receptionistService;

    public PatientPageModelAdvice(
            PatientService patientService,
            DoctorService doctorService,
            ReceptionistService receptionistService
    ) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.receptionistService = receptionistService;
    }

    @ModelAttribute
    public void addAuthenticatedProfileToModel(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            HttpServletRequest request,
            Model model
    ) {
        // Do not add page profile data to API requests.
        if (request.getServletPath().startsWith("/api/")) {
            return;
        }

        if (userDetails == null
                || userDetails.getUserAccount() == null) {
            return;
        }

        Long userAccountId = userDetails.getUserAccountId();

        UserRole role = userDetails.getUserAccount().getRole();

        if (role == null) {
            return;
        }

        switch (role) {
            case PATIENT -> patientService
                    .getPatientByUserAccountId(userAccountId)
                    .filter(Patient::isActive)
                    .ifPresent(patient ->
                            model.addAttribute("patient", patient)
                    );

            case DOCTOR -> {
                DoctorResponse doctor =
                        doctorService.getDoctorByAccount(userAccountId);

                if (doctor.active()) {
                    model.addAttribute("doctor", doctor);
                }
            }

            case RECEPTIONIST -> {
                ReceptionistResponse receptionist =
                        receptionistService.getReceptionistByAccount(
                                userAccountId
                        );

                if (receptionist.active()) {
                    model.addAttribute("receptionist", receptionist);
                }
            }
        }
    }
}
