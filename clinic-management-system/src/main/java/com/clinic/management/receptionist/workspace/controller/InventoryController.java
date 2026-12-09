package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.InventoryForm;
import com.clinic.management.receptionist.workspace.entity.MedicalInventory;
import com.clinic.management.receptionist.workspace.service.RcptBranchService;
import com.clinic.management.receptionist.workspace.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Receptionist - Medical Inventory. Items are deactivated, never deleted. */
@Controller
@RequestMapping("/receptionist/inventory")
public class InventoryController {

    private final InventoryService service;
    private final RcptBranchService branchService;

    public InventoryController(InventoryService service, RcptBranchService branchService) {
        this.service = service;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@RequestParam(name = "keyword", required = false) String keyword,
                       @RequestParam(name = "branchId", required = false) Long branchId,
                       @RequestParam(name = "status", required = false, defaultValue = "all") String status,
                       @RequestParam(name = "category", required = false) String category,
                       @RequestParam(name = "lowStock", required = false, defaultValue = "false") boolean lowStock,
                       @RequestParam(name = "expiry", required = false, defaultValue = "all") String expiry,
                       Model model) {
        model.addAttribute("items", service.search(keyword, branchId, status, category, lowStock, expiry));
        model.addAttribute("branches", branchService.findAllForSelect());
        model.addAttribute("categories", service.categories());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("branchId", branchId);
        model.addAttribute("status", status);
        model.addAttribute("category", category == null ? "" : category);
        model.addAttribute("lowStock", lowStock);
        model.addAttribute("expiry", expiry);
        model.addAttribute("expiryDays", InventoryService.EXPIRY_WARNING_DAYS);
        return "receptionist/inventory/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        MedicalInventory i = service.get(id);
        model.addAttribute("item", i);
        model.addAttribute("branchName", service.branchName(i.getBranchId()));
        model.addAttribute("lowStock", InventoryService.isLowStock(i));
        model.addAttribute("expired", InventoryService.isExpired(i));
        model.addAttribute("expiringSoon", InventoryService.isExpiringSoon(i));
        return "receptionist/inventory/view";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new InventoryForm());
        return formView(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") InventoryForm form, BindingResult result, Model model,
                         RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                MedicalInventory i = service.create(form);
                ra.addFlashAttribute("success", "Item #" + i.getId() + " added.");
                return "redirect:/receptionist/inventory/" + i.getId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return formView(model, null);
    }

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("form", service.toForm(service.get(id)));
        return formView(model, id);
    }

    @PostMapping("/{id:\\d+}")
    public String update(@PathVariable("id") Long id, @Valid @ModelAttribute("form") InventoryForm form,
                         BindingResult result, Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form);
                ra.addFlashAttribute("success", "Item updated.");
                return "redirect:/receptionist/inventory/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return formView(model, id);
    }

    @PostMapping("/{id:\\d+}/stock")
    public String stock(@PathVariable("id") Long id, @RequestParam(name = "quantity", required = false) Integer quantity,
                        RedirectAttributes ra) {
        try {
            service.updateStock(id, quantity);
            ra.addFlashAttribute("success", "Stock quantity updated.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/inventory/" + id;
    }

    @PostMapping("/{id:\\d+}/reorder")
    public String reorder(@PathVariable("id") Long id, @RequestParam(name = "level", required = false) Integer level,
                          RedirectAttributes ra) {
        try {
            service.updateReorderLevel(id, level);
            ra.addFlashAttribute("success", "Reorder level updated.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/inventory/" + id;
    }

    @PostMapping("/{id:\\d+}/activate")
    public String activate(@PathVariable("id") Long id, RedirectAttributes ra) {
        return toggle(id, true, ra);
    }

    @PostMapping("/{id:\\d+}/deactivate")
    public String deactivate(@PathVariable("id") Long id, RedirectAttributes ra) {
        return toggle(id, false, ra);
    }

    private String toggle(Long id, boolean active, RedirectAttributes ra) {
        try {
            service.setActive(id, active);
            ra.addFlashAttribute("success", "Item " + (active ? "activated." : "deactivated. The record is kept."));
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/inventory/" + id;
    }

    private String formView(Model model, Long id) {
        model.addAttribute("itemId", id);
        model.addAttribute("branches", branchService.findActiveForSelect());
        return "receptionist/inventory/form";
    }
}
