
package com.clinic.management.receptionist.controller;

import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.service.ReceptionistService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReceptionistController {

    private final ReceptionistService receptionistService;

    public ReceptionistController(ReceptionistService receptionistService) {
        this.receptionistService = receptionistService;
    }

    @GetMapping("/receptionist/dashboard")
    public String dashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Receptionist receptionist =
                receptionistService.getReceptionistByUserAccountId(
                        userDetails.getId()
                );

        long todayAppointmentCount =
                receptionistService.getTodayAppointmentCount(
                        receptionist.getBranch().getId()
                );

        long totalRegisteredPatients =
                receptionistService.getTotalRegisteredPatients();

        model.addAttribute("receptionist", receptionist);
        model.addAttribute("todayAppointmentCount", todayAppointmentCount);
        model.addAttribute("totalRegisteredPatients", totalRegisteredPatients);

        return "receptionist/dashboard";
    }

    @GetMapping("/receptionist/profile")
    public String profile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Receptionist receptionist =
                receptionistService.getReceptionistByUserAccountId(
                        userDetails.getId()
                );

        model.addAttribute("receptionist", receptionist);

        return "receptionist/profile";
    }

    @PostMapping("/receptionist/profile/update")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam String fullName,
            @RequestParam String phone,
            RedirectAttributes redirectAttributes) {

        try {
            receptionistService.updateReceptionistProfile(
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

        return "redirect:/receptionist/profile";
    }
}
