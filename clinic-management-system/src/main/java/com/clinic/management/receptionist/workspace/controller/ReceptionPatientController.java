package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.PatientForm;
import com.clinic.management.receptionist.workspace.dto.PatientInfo;
import com.clinic.management.receptionist.workspace.service.RcptAppointmentService;
import com.clinic.management.receptionist.workspace.service.PatientManagementService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Receptionist - Patient Management. Mapped under /receptionist/patients so it does not clash with the
 * teammate's own PatientController (GET /patients). There is no delete: patient records are preserved.
 */
@Controller
@RequestMapping("/receptionist/patients")
public class ReceptionPatientController {

    private final PatientManagementService patientService;
    private final RcptAppointmentService appointmentService;

    public ReceptionPatientController(PatientManagementService patientService, RcptAppointmentService appointmentService) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public String list(@RequestParam(name = "keyword", required = false) String keyword, Model model) {
        model.addAttribute("patients", patientService.search(keyword));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "receptionist/rpatients/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        PatientInfo p = patientService.get(id);
        model.addAttribute("patient", p);
        model.addAttribute("history", appointmentService.toRows(patientService.history(id)));
        return "receptionist/rpatients/view";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new PatientForm());
        model.addAttribute("patientId", null);
        return "receptionist/rpatients/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") PatientForm form, BindingResult result, Model model,
                         RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                Long newId = patientService.register(form);
                ra.addFlashAttribute("success", "Patient #" + newId + " registered.");
                return "redirect:/receptionist/patients/" + newId;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("patientId", null);
        return "receptionist/rpatients/form";
    }

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("form", patientService.toForm(patientService.get(id)));
        model.addAttribute("patientId", id);
        return "receptionist/rpatients/form";
    }

    @PostMapping("/{id:\\d+}")
    public String update(@PathVariable("id") Long id, @Valid @ModelAttribute("form") PatientForm form,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                patientService.update(id, form);
                ra.addFlashAttribute("success", "Patient updated.");
                return "redirect:/receptionist/patients/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("patientId", id);
        return "receptionist/rpatients/form";
    }
}
