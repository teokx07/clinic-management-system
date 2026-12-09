package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.RescheduleForm;
import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import com.clinic.management.receptionist.workspace.security.AuthInterceptor;
import com.clinic.management.receptionist.workspace.service.RescheduleService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Receptionist - Reschedule Requests: submit on behalf of a patient and view status. No approve / reject here. */
@Controller
@RequestMapping("/receptionist/reschedules")
public class RescheduleController {

    private final RescheduleService rescheduleService;

    public RescheduleController(RescheduleService rescheduleService) {
        this.rescheduleService = rescheduleService;
    }

    @GetMapping
    public String list(@RequestParam(name = "appointmentId", required = false) Long appointmentId,
                       @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
                       Model model) {
        try {
            model.addAttribute("rows", rescheduleService.search(appointmentId, status));
        } catch (BusinessRuleException ex) {
            model.addAttribute("rows", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("appointmentId", appointmentId);
        model.addAttribute("status", status);
        model.addAttribute("statuses", RescheduleStatus.values());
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
        model.addAttribute("form", form);
        return "receptionist/reschedules/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") RescheduleForm form, BindingResult result,
                         @SessionAttribute(name = AuthInterceptor.SESSION_STAFF_ID, required = false) Long staffId,
                         RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                RescheduleRequest r = rescheduleService.submit(form, staffId);
                ra.addFlashAttribute("success", "Reschedule request #" + r.getId()
                        + " submitted. The new time is reserved for 30 minutes while the doctor decides.");
                return "redirect:/receptionist/reschedules/" + r.getId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return "receptionist/reschedules/form";
    }
}
