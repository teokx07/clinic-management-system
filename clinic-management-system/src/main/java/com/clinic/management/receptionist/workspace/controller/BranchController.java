package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.BranchForm;
import com.clinic.management.receptionist.workspace.dto.HoursForm;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.receptionist.workspace.service.RcptBranchService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * Clinic Branch Management. Receptionist: view branches, update branch details,
 * view and update operating hours. No create / delete.
 */
@Controller
@RequestMapping("/receptionist/branches")
public class BranchController {

    private final RcptBranchService branchService;

    public BranchController(RcptBranchService branchService) {
        this.branchService = branchService;
    }

    // ---------- list / search ----------

    @GetMapping
    public String list(@RequestParam(name = "keyword", required = false) String keyword,
                       @RequestParam(name = "status", required = false, defaultValue = "all") String status,
                       Model model) {
        model.addAttribute("branches", branchService.search(keyword, status));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("status", status);
        return "receptionist/branch/list";
    }

    // ---------- view ----------

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("branch", branchService.get(id));
        model.addAttribute("hours", branchService.getHours(id));
        return "receptionist/branch/view";
    }

    // ---------- update branch details ----------

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        Branch branch = branchService.get(id);
        BranchForm form = new BranchForm();
        form.setBranchName(branch.getBranchName());
        form.setPhone(branch.getPhone());
        form.setEmail(branch.getEmail());
        form.setAddress(branch.getAddress());
        form.setCity(branch.getCity());
        form.setState(branch.getState());
        form.setPostcode(branch.getPostcode());
        form.setConsultationFee(branch.getConsultationFee());
        model.addAttribute("form", form);
        return formView(model, id);
    }

    @PostMapping("/{id:\\d+}")
    public String update(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("form") BranchForm form,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        branchService.get(id);
        if (!result.hasErrors()) {
            try {
                branchService.update(id, form);
                redirectAttributes.addFlashAttribute("success", "Branch details updated successfully.");
                return "redirect:/receptionist/branches/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return formView(model, id);
    }

    // ---------- operating hours ----------

    @GetMapping("/{id:\\d+}/hours")
    public String hoursForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("form", branchService.buildHoursForm(id));
        return hoursView(model, id);
    }

    @PostMapping("/{id:\\d+}/hours")
    public String saveHours(@PathVariable("id") Long id,
                            @ModelAttribute("form") HoursForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        try {
            if (!result.hasErrors()) {
                Map<String, String> problems = branchService.validateHours(form);
                problems.forEach((field, message) -> result.rejectValue(field, "invalid.hours", message));
            }
            if (!result.hasErrors()) {
                RcptBranchService.HoursUpdateResult outcome = branchService.updateHours(id, form);
                if (outcome.saved()) {
                    redirectAttributes.addFlashAttribute("success", "Operating hours updated successfully.");
                    return "redirect:/receptionist/branches/" + id;
                }
                form.setConfirmAffected(false);
                model.addAttribute("affected", outcome.affected());
            }
        } catch (BusinessRuleException ex) {
            FormErrors.reject(result, ex);
        }
        return hoursView(model, id);
    }

    // ---------- helpers ----------

    private String formView(Model model, Long branchId) {
        model.addAttribute("creating", false);
        model.addAttribute("branchId", branchId);
        model.addAttribute("states", RcptBranchService.MALAYSIAN_STATES);
        return "receptionist/branch/form";
    }

    private String hoursView(Model model, Long id) {
        model.addAttribute("branch", branchService.get(id));
        return "receptionist/branch/hours";
    }
}
