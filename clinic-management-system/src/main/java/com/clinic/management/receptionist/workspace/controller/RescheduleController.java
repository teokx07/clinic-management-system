package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.common.enums.AppointmentVisitType;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.RescheduleForm;
import com.clinic.management.receptionist.workspace.service.RescheduleService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/receptionist/reschedules")
public class RescheduleController {

    private final RescheduleService rescheduleService;

    public RescheduleController(RescheduleService rescheduleService) {
        this.rescheduleService = rescheduleService;
    }

    @GetMapping
    public String list(@RequestParam(name = "appointmentId", required = false) Long appointmentId, Model model) {
        model.addAttribute("rows", rescheduleService.search(appointmentId));
        model.addAttribute("appointmentId", appointmentId);
        return "receptionist/reschedules/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("row", rescheduleService.get(id));
        return "receptionist/reschedules/view";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(name = "appointmentId", required = false) Long appointmentId, Model model) {
        RescheduleForm form = new RescheduleForm();
        form.setAppointmentId(appointmentId);
        Appointment a = rescheduleService.findAppointment(appointmentId);
        form.setVisitType(a != null ? a.getVisitType() : AppointmentVisitType.STANDARD);
        model.addAttribute("form", form);
        model.addAttribute("visitTypes", AppointmentVisitType.values());
        return "receptionist/reschedules/form";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal CustomUserDetails user,
                         @Valid @ModelAttribute("form") RescheduleForm form, BindingResult result,
                         Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                rescheduleService.reschedule(user.getUserAccount(), form);
                ra.addFlashAttribute("success", "Appointment #" + form.getAppointmentId()
                        + " has been rescheduled. The patient is notified by e-mail.");
                return "redirect:/receptionist/appointments/" + form.getAppointmentId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("visitTypes", AppointmentVisitType.values());
        return "receptionist/reschedules/form";
    }
}
