package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.DoctorForm;
import com.clinic.management.receptionist.workspace.entity.RcptDoctor;
import com.clinic.management.receptionist.workspace.service.RcptBranchService;
import com.clinic.management.receptionist.workspace.service.RcptDoctorService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Receptionist - Doctor Management. There is deliberately no "create doctor" and no schedule editing. */
@Controller
@RequestMapping("/receptionist/doctors")
public class RcptDoctorController {

    private final RcptDoctorService doctorService;
    private final RcptBranchService branchService;

    public RcptDoctorController(RcptDoctorService doctorService, RcptBranchService branchService) {
        this.doctorService = doctorService;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@RequestParam(name = "keyword", required = false) String keyword,
                       @RequestParam(name = "branchId", required = false) Long branchId,
                       @RequestParam(name = "status", required = false, defaultValue = "all") String status,
                       Model model) {
        model.addAttribute("doctors", doctorService.search(keyword, branchId, status));
        model.addAttribute("branches", branchService.findAllForSelect());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("branchId", branchId);
        model.addAttribute("status", status);
        return "receptionist/doctors/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        RcptDoctor d = doctorService.get(id);
        model.addAttribute("doctor", d);
        model.addAttribute("branchName", doctorService.branchName(d.getBranchId()));
        model.addAttribute("schedules", doctorService.schedules(id));
        model.addAttribute("upcoming", doctorService.upcomingAppointments(id));
        return "receptionist/doctors/view";
    }

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("form", doctorService.toForm(doctorService.get(id)));
        return formView(model, id);
    }

    @PostMapping("/{id:\\d+}")
    public String update(@PathVariable("id") Long id, @Valid @ModelAttribute("form") DoctorForm form,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                doctorService.update(id, form);
                ra.addFlashAttribute("success", "Doctor profile updated.");
                return "redirect:/receptionist/doctors/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return formView(model, id);
    }

    @PostMapping("/{id:\\d+}/activate")
    public String activate(@PathVariable("id") Long id, RedirectAttributes ra) {
        try {
            doctorService.setActive(id, true);
            ra.addFlashAttribute("success", "Doctor activated.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/doctors/" + id;
    }

    @PostMapping("/{id:\\d+}/deactivate")
    public String deactivate(@PathVariable("id") Long id, RedirectAttributes ra) {
        try {
            long upcoming = doctorService.setActive(id, false);
            ra.addFlashAttribute("success", "Doctor deactivated."
                    + (upcoming > 0 ? " Note: " + upcoming + " upcoming pending/confirmed appointment(s) are still assigned to this doctor."
                    : ""));
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/doctors/" + id;
    }

    private String formView(Model model, Long id) {
        model.addAttribute("doctorId", id);
        model.addAttribute("branches", branchService.findAllForSelect());
        return "receptionist/doctors/form";
    }
}
