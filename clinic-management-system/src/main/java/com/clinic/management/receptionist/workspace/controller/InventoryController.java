package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.medication.dto.MedicationInventoryResponse;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.InventoryForm;
import com.clinic.management.receptionist.workspace.service.InventoryService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Receptionist - Medical Inventory (real stock batches of the receptionist's own branch). */
@Controller
@RequestMapping("/receptionist/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails user,
                       @RequestParam(name = "keyword", required = false) String keyword,
                       @RequestParam(name = "lowStock", required = false, defaultValue = "false") boolean lowStock,
                       @RequestParam(name = "expiry", required = false, defaultValue = "all") String expiry,
                       Model model) {
        model.addAttribute("items", service.search(user.getUserAccount(), keyword, lowStock, expiry));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("lowStock", lowStock);
        model.addAttribute("expiry", expiry);
        model.addAttribute("expiryDays", InventoryService.EXPIRY_WARNING_DAYS);
        return "receptionist/inventory/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@AuthenticationPrincipal CustomUserDetails user, @PathVariable("id") Long id, Model model) {
        MedicationInventoryResponse i = service.get(user.getUserAccount(), id);
        model.addAttribute("item", i);
        model.addAttribute("expired", InventoryService.isExpired(i));
        model.addAttribute("expiringSoon", InventoryService.isExpiringSoon(i));
        model.addAttribute("movements", service.movements(user.getUserAccount(), id));
        return "receptionist/inventory/view";
    }

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("form", new InventoryForm());
        return formView(user, model, null);
    }

    @PostMapping
    public String create(@AuthenticationPrincipal CustomUserDetails user,
                         @Valid @ModelAttribute("form") InventoryForm form, BindingResult result, Model model,
                         RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                MedicationInventoryResponse i = service.create(user.getUserAccount(), form);
                ra.addFlashAttribute("success", "Stock batch #" + i.getInventoryId() + " added.");
                return "redirect:/receptionist/inventory/" + i.getInventoryId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            } catch (org.springframework.dao.DataIntegrityViolationException ex) {
                FormErrors.reject(result, new BusinessRuleException("batchNumber",
                        "This batch number already exists for this medicine in your branch."));
            }
        }
        return formView(user, model, null);
    }

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@AuthenticationPrincipal CustomUserDetails user, @PathVariable("id") Long id,
                           Model model) {
        MedicationInventoryResponse i = service.get(user.getUserAccount(), id);
        model.addAttribute("form", service.toForm(i));
        model.addAttribute("item", i);
        return formView(user, model, id);
    }

    @PostMapping("/{id:\\d+}")
    public String update(@AuthenticationPrincipal CustomUserDetails user, @PathVariable("id") Long id,
                         @Valid @ModelAttribute("form") InventoryForm form, BindingResult result, Model model,
                         RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.update(user.getUserAccount(), id, form);
                ra.addFlashAttribute("success", "Stock updated.");
                return "redirect:/receptionist/inventory/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        model.addAttribute("item", service.get(user.getUserAccount(), id));
        return formView(user, model, id);
    }

    @PostMapping("/{id:\\d+}/writeoff")
    public String writeOff(@AuthenticationPrincipal CustomUserDetails user, @PathVariable("id") Long id,
                           @RequestParam(name = "reason", required = false) String reason, RedirectAttributes ra) {
        try {
            service.writeOff(user.getUserAccount(), id, reason);
            ra.addFlashAttribute("success", "Expired stock written off. The record is kept in the history.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/inventory/" + id;
    }

    private String formView(CustomUserDetails user, Model model, Long id) {
        model.addAttribute("itemId", id);
        model.addAttribute("medications", id == null ? service.activeMedications(user.getUserAccount()) : null);
        return "receptionist/inventory/form";
    }
}
