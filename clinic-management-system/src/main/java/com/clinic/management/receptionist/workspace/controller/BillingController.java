package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.dto.BillForm;
import com.clinic.management.receptionist.workspace.dto.BillItemForm;
import com.clinic.management.receptionist.workspace.dto.PaymentForm;
import com.clinic.management.receptionist.workspace.entity.RcptBill;
import com.clinic.management.receptionist.workspace.entity.RcptBillItem;
import com.clinic.management.receptionist.workspace.entity.BillStatus;
import com.clinic.management.receptionist.workspace.entity.RcptPayment;
import com.clinic.management.receptionist.workspace.entity.PaymentMethod;
import com.clinic.management.receptionist.workspace.service.BillingService;
import com.clinic.management.receptionist.workspace.service.ReceiptEmailService;

import com.clinic.management.receptionist.workspace.dto.BillingViews.BillDetail;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.security.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/receptionist/billing")
public class BillingController {

    private final BillingService billingService;
    private final ReceiptEmailService receiptEmailService;

    public BillingController(BillingService billingService, ReceiptEmailService receiptEmailService) {
        this.billingService = billingService;
        this.receiptEmailService = receiptEmailService;
    }

    // =====================================================================
    // Bills
    // =====================================================================

    @GetMapping
    public String list(@RequestParam(name = "billId", required = false) Long billId,
                       @RequestParam(name = "patientId", required = false) Long patientId,
                       @RequestParam(name = "appointmentId", required = false) Long appointmentId,
                       @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
                       @RequestParam(name = "from", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(name = "to", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       Model model) {
        try {
            model.addAttribute("bills", billingService.searchBills(billId, patientId, appointmentId, status, from, to));
        } catch (BusinessRuleException ex) {
            model.addAttribute("bills", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("billId", billId);
        model.addAttribute("patientId", patientId);
        model.addAttribute("appointmentId", appointmentId);
        model.addAttribute("status", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("statuses", BillStatus.values());
        return "receptionist/billing/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("detail", billingService.getDetail(id));
        return "receptionist/billing/view";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(name = "patientId", required = false) Long patientId,
                          @RequestParam(name = "appointmentId", required = false) Long appointmentId,
                          @RequestParam(name = "medicalRecordId", required = false) Long medicalRecordId,
                          Model model) {
        BillForm form = new BillForm();
        form.setPatientId(patientId);
        form.setAppointmentId(appointmentId);
        form.setMedicalRecordId(medicalRecordId);
        model.addAttribute("form", form);
        return billFormView(model, true, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") BillForm form,
                         BindingResult result,
                         @SessionAttribute(name = AuthInterceptor.SESSION_STAFF_ID, required = false) Long staffId,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                RcptBill bill = billingService.createBill(form, staffId);
                redirectAttributes.addFlashAttribute("success", "Bill #" + bill.getId() + " was created.");
                return "redirect:/receptionist/billing/" + bill.getId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return billFormView(model, true, null);
    }

    @GetMapping("/{id:\\d+}/edit")
    public String editForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        BillDetail detail = billingService.getDetail(id);
        if (!detail.isEditable()) {
            redirectAttributes.addFlashAttribute("error",
                    "This bill can no longer be edited (it is cancelled, paid, or already has a payment).");
            return "redirect:/receptionist/billing/" + id;
        }
        RcptBill bill = detail.getBill();
        BillForm form = new BillForm();
        form.setPatientId(bill.getPatientId());
        form.setAppointmentId(bill.getAppointmentId());
        form.setMedicalRecordId(bill.getMedicalRecordId());
        form.setDiscount(bill.getDiscount());
        form.setNotes(bill.getNotes());
        form.getItems().clear();
        for (RcptBillItem item : detail.getItems()) {
            BillItemForm row = new BillItemForm();
            row.setDescription(item.getDescription());
            row.setQuantity(item.getQuantity());
            row.setMedicalRecordTestId(item.getMedicalRecordTestId());
            row.setUnitPrice(item.getUnitPrice());
            form.getItems().add(row);
        }
        model.addAttribute("form", form);
        return billFormView(model, false, id);
    }

    @PostMapping("/{id:\\d+}")
    public String update(@PathVariable("id") Long id,
                         @Valid @ModelAttribute("form") BillForm form,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                billingService.updateBill(id, form);
                redirectAttributes.addFlashAttribute("success", "Bill #" + id + " was updated.");
                return "redirect:/receptionist/billing/" + id;
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return billFormView(model, false, id);
    }

    @PostMapping("/{id:\\d+}/cancel")
    public String cancel(@PathVariable("id") Long id,
                         @RequestParam(name = "reason", required = false) String reason,
                         RedirectAttributes redirectAttributes) {
        try {
            billingService.cancelBill(id, reason);
            redirectAttributes.addFlashAttribute("success", "Bill #" + id + " was cancelled. The record is kept.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/billing/" + id;
    }

    // =====================================================================
    // Payments
    // =====================================================================

    @GetMapping("/{id:\\d+}/pay")
    public String payForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        BillDetail detail = billingService.getDetail(id);
        if (detail.getBill().getStatus() != BillStatus.UNPAID) {
            redirectAttributes.addFlashAttribute("error", "Payments can only be recorded for unpaid bills.");
            return "redirect:/receptionist/billing/" + id;
        }
        PaymentForm form = new PaymentForm();
        form.setAmount(detail.getBalance());
        form.setPaymentMethod(PaymentMethod.CASH);
        model.addAttribute("form", form);
        return payView(model, detail);
    }

    @PostMapping("/{id:\\d+}/pay")
    public String pay(@PathVariable("id") Long id,
                      @Valid @ModelAttribute("form") PaymentForm form,
                      BindingResult result,
                      @SessionAttribute(name = AuthInterceptor.SESSION_STAFF_ID, required = false) Long staffId,
                      Model model,
                      RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                RcptPayment payment = billingService.recordPayment(id, form, staffId);
                redirectAttributes.addFlashAttribute("success",
                        "Payment recorded. Receipt no. " + receiptNumber(payment.getId()) + " is ready.");
                return "redirect:/receptionist/billing/payments/" + payment.getId() + "/receipt";
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return payView(model, billingService.getDetail(id));
    }

    @GetMapping("/payments")
    public String payments(@RequestParam(name = "billId", required = false) Long billId,
                           @RequestParam(name = "patientId", required = false) Long patientId,
                           @RequestParam(name = "reference", required = false) String reference,
                           @RequestParam(name = "from", required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(name = "to", required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           Model model) {
        try {
            model.addAttribute("payments", billingService.searchPayments(billId, patientId, reference, from, to));
        } catch (BusinessRuleException ex) {
            model.addAttribute("payments", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("billId", billId);
        model.addAttribute("patientId", patientId);
        model.addAttribute("reference", reference == null ? "" : reference);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "receptionist/billing/payments";
    }

    @GetMapping("/payments/{paymentId:\\d+}/receipt")
    public String receipt(@PathVariable("paymentId") Long paymentId, Model model) {
        model.addAttribute("receipt", billingService.getReceipt(paymentId));
        model.addAttribute("receiptNo", receiptNumber(paymentId));
        return "receptionist/billing/receipt";
    }

    /** Additional function: e-mail the receipt to the patient (Gmail). */
    @PostMapping("/payments/{paymentId:\\d+}/email")
    public String emailReceipt(@PathVariable("paymentId") Long paymentId, RedirectAttributes redirectAttributes) {
        try {
            String to = receiptEmailService.sendReceipt(paymentId);
            redirectAttributes.addFlashAttribute("success", "Receipt emailed to " + to + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/billing/payments/" + paymentId + "/receipt";
    }

    // =====================================================================
    // helpers
    // =====================================================================

    private String billFormView(Model model, boolean creating, Long billId) {
        model.addAttribute("creating", creating);
        model.addAttribute("billId", billId);
        return "receptionist/billing/form";
    }

    private String payView(Model model, BillDetail detail) {
        model.addAttribute("detail", detail);
        // Counter payments only: online payments are processed through the system, not recorded by hand.
        model.addAttribute("methods", PaymentMethod.counterMethods());
        return "receptionist/billing/pay";
    }

    private static String receiptNumber(Long paymentId) {
        return String.format("RCP-%06d", paymentId);
    }
}
