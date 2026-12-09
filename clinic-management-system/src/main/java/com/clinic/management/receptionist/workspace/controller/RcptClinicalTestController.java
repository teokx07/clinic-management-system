package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.clinicaltest.entity.ClinicalTestType;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.TestResultForm;
import com.clinic.management.receptionist.workspace.dto.TestTypeForm;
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
                        @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                        Model model) {
        model.addAttribute("types", service.searchTypes(keyword, status, userAccountId));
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
    public String createType(@Valid @ModelAttribute("form") TestTypeForm form,
                             BindingResult result,
                             @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                             Model model,
                             RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                ClinicalTestType t = service.createType(form, userAccountId);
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
    public String editType(@PathVariable("id") Long id,
                           @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                           Model model) {
        model.addAttribute("form", service.toForm(service.getType(id, userAccountId)));
        model.addAttribute("typeId", id);
        return "receptionist/clinicaltests/type-form";
    }

    @PostMapping("/types/{id:\\d+}")
    public String updateType(@PathVariable("id") Long id,
                             @Valid @ModelAttribute("form") TestTypeForm form,
                             BindingResult result,
                             @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                             Model model,
                             RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.updateType(id, form, userAccountId);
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
    public String activateType(@PathVariable("id") Long id,
                               @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                               RedirectAttributes ra) {
        return toggleType(id, true, userAccountId, ra);
    }

    @PostMapping("/types/{id:\\d+}/deactivate")
    public String deactivateType(@PathVariable("id") Long id,
                                 @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                                 RedirectAttributes ra) {
        return toggleType(id, false, userAccountId, ra);
    }

    private String toggleType(Long id, boolean active, Long userAccountId, RedirectAttributes ra) {
        try {
            service.setTypeActive(id, active, userAccountId);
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
                          @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                          Model model) {
        try {
            model.addAttribute("rows", service.searchTests(medicalRecordId, testTypeId, status, userAccountId));
        } catch (BusinessRuleException ex) {
            model.addAttribute("rows", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("types", service.searchTypes(null, "all", userAccountId));
        model.addAttribute("medicalRecordId", medicalRecordId);
        model.addAttribute("testTypeId", testTypeId);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ClinicalTestStatus.values());
        model.addAttribute("pending", service.countByStatus(ClinicalTestStatus.PENDING, userAccountId));
        model.addAttribute("recorded", service.countByStatus(ClinicalTestStatus.RECORDED, userAccountId));
        model.addAttribute("reviewed", service.countByStatus(ClinicalTestStatus.REVIEWED, userAccountId));
        return "receptionist/clinicaltests/results";
    }

    @GetMapping("/results/{id:\\d+}")
    public String resultForm(@PathVariable("id") Long id,
                             @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                             Model model) {
        OrderedTest t = service.getTest(id, userAccountId);
        TestResultForm form = new TestResultForm();
        form.setTestResult(t.getResultValue());
        form.setResultNotes(t.getResultNotes());
        model.addAttribute("form", form);
        return resultView(model, t);
    }

    @PostMapping("/results/{id:\\d+}")
    public String saveResult(@PathVariable("id") Long id,
                             @Valid @ModelAttribute("form") TestResultForm form,
                             BindingResult result,
                             @SessionAttribute(name = AuthInterceptor.SESSION_USER_ACCOUNT, required = false) Long userAccountId,
                             Model model,
                             RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.saveResult(id, form, userAccountId);
                ra.addFlashAttribute("success", "Result saved. The test status is now RECORDED.");
                return "redirect:/receptionist/clinical-tests/results/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return resultView(model, service.getTest(id, userAccountId));
    }

    private String resultView(Model model, OrderedTest t) {
        model.addAttribute("test", t);
        model.addAttribute("testName", t.getClinicalTestType() != null
                ? t.getClinicalTestType().getTestName()
                : "Clinical Test #" + t.getOrderedTestId());
        model.addAttribute("blocked", service.whyNotEditable(t));
        model.addAttribute("histories", service.getHistory(t.getOrderedTestId()));
        return "receptionist/clinicaltests/result-form";
    }
}
