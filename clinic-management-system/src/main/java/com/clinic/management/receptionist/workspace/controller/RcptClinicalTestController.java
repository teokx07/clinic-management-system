package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.TestResultForm;
import com.clinic.management.receptionist.workspace.dto.TestTypeForm;
import com.clinic.management.receptionist.workspace.entity.RcptClinicalTestType;
import com.clinic.management.receptionist.workspace.entity.MedicalRecordTest;
import com.clinic.management.receptionist.workspace.entity.TestStatus;
import com.clinic.management.receptionist.workspace.security.AuthInterceptor;
import com.clinic.management.receptionist.workspace.service.ClinicalTestService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Receptionist - Clinical Test Management: 5.1 test types, 5.2 test results. */
@Controller
@RequestMapping("/receptionist/clinical-tests")
public class RcptClinicalTestController {

    private final ClinicalTestService service;

    public RcptClinicalTestController(ClinicalTestService service) {
        this.service = service;
    }

    // ------------------------------------------------------------ 5.1 test types

    @GetMapping({"", "/types"})
    public String types(@RequestParam(name = "keyword", required = false) String keyword,
                        @RequestParam(name = "status", required = false, defaultValue = "all") String status,
                        Model model) {
        model.addAttribute("types", service.searchTypes(keyword, status));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("status", status);
        return "receptionist/clinicaltests/types";
    }

    @GetMapping("/types/new")
    public String newType(Model model) {
        model.addAttribute("form", new TestTypeForm());
        model.addAttribute("typeId", null);
        return "receptionist/clinicaltests/type-form";
    }

    @PostMapping("/types")
    public String createType(@Valid @ModelAttribute("form") TestTypeForm form, BindingResult result, Model model,
                             RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                RcptClinicalTestType t = service.createType(form);
                ra.addFlashAttribute("success", "Test type \"" + t.getTestName() + "\" added.");
                return "redirect:/receptionist/clinical-tests/types";
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("typeId", null);
        return "receptionist/clinicaltests/type-form";
    }

    @GetMapping("/types/{id:\\d+}/edit")
    public String editType(@PathVariable("id") Long id, Model model) {
        model.addAttribute("form", service.toForm(service.getType(id)));
        model.addAttribute("typeId", id);
        return "receptionist/clinicaltests/type-form";
    }

    @PostMapping("/types/{id:\\d+}")
    public String updateType(@PathVariable("id") Long id, @Valid @ModelAttribute("form") TestTypeForm form,
                             BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.updateType(id, form);
                ra.addFlashAttribute("success", "Test type updated.");
                return "redirect:/receptionist/clinical-tests/types";
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("typeId", id);
        return "receptionist/clinicaltests/type-form";
    }

    @PostMapping("/types/{id:\\d+}/activate")
    public String activateType(@PathVariable("id") Long id, RedirectAttributes ra) {
        return toggleType(id, true, ra);
    }

    @PostMapping("/types/{id:\\d+}/deactivate")
    public String deactivateType(@PathVariable("id") Long id, RedirectAttributes ra) {
        return toggleType(id, false, ra);
    }

    private String toggleType(Long id, boolean active, RedirectAttributes ra) {
        try {
            service.setTypeActive(id, active);
            ra.addFlashAttribute("success", "Test type " + (active ? "activated." : "deactivated."));
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/clinical-tests/types";
    }

    // ------------------------------------------------------------ 5.2 test results

    @GetMapping("/results")
    public String results(@RequestParam(name = "medicalRecordId", required = false) Long medicalRecordId,
                          @RequestParam(name = "testTypeId", required = false) Long testTypeId,
                          @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
                          Model model) {
        try {
            model.addAttribute("rows", service.searchTests(medicalRecordId, testTypeId, status));
        } catch (BusinessRuleException ex) {
            model.addAttribute("rows", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("types", service.searchTypes(null, "all"));
        model.addAttribute("medicalRecordId", medicalRecordId);
        model.addAttribute("testTypeId", testTypeId);
        model.addAttribute("status", status);
        model.addAttribute("statuses", TestStatus.values());
        model.addAttribute("pending", service.countByStatus(TestStatus.REQUESTED));
        model.addAttribute("completed", service.countByStatus(TestStatus.COMPLETED));
        return "receptionist/clinicaltests/results";
    }

    @GetMapping("/results/{id:\\d+}")
    public String resultForm(@PathVariable("id") Long id, Model model) {
        MedicalRecordTest t = service.getTest(id);
        TestResultForm form = new TestResultForm();
        form.setTestResult(t.getTestResult());
        model.addAttribute("form", form);
        return resultView(model, t);
    }

    @PostMapping("/results/{id:\\d+}")
    public String saveResult(@PathVariable("id") Long id, @Valid @ModelAttribute("form") TestResultForm form,
                             BindingResult result,
                             @SessionAttribute(name = AuthInterceptor.SESSION_STAFF_ID, required = false) Long staffId,
                             Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.saveResult(id, form, staffId);
                ra.addFlashAttribute("success", "Result saved. The test is now COMPLETED.");
                return "redirect:/receptionist/clinical-tests/results/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return resultView(model, service.getTest(id));
    }

    private String resultView(Model model, MedicalRecordTest t) {
        model.addAttribute("test", t);
        model.addAttribute("testName", service.testName(t.getClinicalTestTypeId()));
        model.addAttribute("blocked", service.whyNotEditable(t));
        return "receptionist/clinicaltests/result-form";
    }
}
