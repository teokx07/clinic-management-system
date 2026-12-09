package com.clinic.management.receptionist.workspace.controller;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.common.FormErrors;
import com.clinic.management.receptionist.workspace.dto.AppointmentForm;
import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.entity.AppointmentStatus;
import com.clinic.management.receptionist.workspace.entity.AppointmentType;
import com.clinic.management.receptionist.workspace.entity.VisitType;
import com.clinic.management.receptionist.workspace.security.AuthInterceptor;
import com.clinic.management.receptionist.workspace.service.RcptAppointmentService;
import com.clinic.management.receptionist.workspace.service.RcptBranchService;
import com.clinic.management.receptionist.workspace.service.RcptDoctorService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Receptionist - Appointment Management (no approve / reject / confirm of online requests). */
@Controller
@RequestMapping("/receptionist/appointments")
public class RcptAppointmentController {

    private final RcptAppointmentService appointmentService;
    private final RcptDoctorService doctorService;
    private final RcptBranchService branchService;

    public RcptAppointmentController(RcptAppointmentService appointmentService, RcptDoctorService doctorService,
                                 RcptBranchService branchService) {
        this.appointmentService = appointmentService;
        this.doctorService = doctorService;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@RequestParam(name = "appointmentId", required = false) Long appointmentId,
                       @RequestParam(name = "patientId", required = false) Long patientId,
                       @RequestParam(name = "doctorId", required = false) Long doctorId,
                       @RequestParam(name = "branchId", required = false) Long branchId,
                       @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
                       @RequestParam(name = "from", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(name = "to", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       Model model) {
        try {
            model.addAttribute("rows", appointmentService.search(appointmentId, patientId, doctorId, branchId,
                    status, from, to));
        } catch (BusinessRuleException ex) {
            model.addAttribute("rows", List.of());
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("counts", appointmentService.statusCounts());
        model.addAttribute("statuses", AppointmentStatus.values());
        model.addAttribute("doctors", doctorService.search(null, null, "all"));
        model.addAttribute("branches", branchService.findAllForSelect());
        model.addAttribute("appointmentId", appointmentId);
        model.addAttribute("patientId", patientId);
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("branchId", branchId);
        model.addAttribute("status", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "receptionist/appointments/list";
    }

    @GetMapping("/{id:\\d+}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("row", appointmentService.getRow(id));
        return "receptionist/appointments/view";
    }

    /** Doctor availability check: free 15-minute start times for one doctor on one date. */
    @GetMapping("/availability")
    public String availability(@RequestParam(name = "doctorId", required = false) Long doctorId,
                               @RequestParam(name = "date", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam(name = "visitType", required = false, defaultValue = "STANDARD") VisitType visitType,
                               @RequestParam(name = "patientId", required = false) Long patientId,
                               Model model) {
        List<LocalTime> slots = List.of();
        if (doctorId != null && date != null) {
            try {
                slots = appointmentService.availability(doctorId, date, visitType);
                if (date.isBefore(LocalDate.now())) {
                    slots = List.of();
                    model.addAttribute("error", "That date has already passed.");
                }
            } catch (BusinessRuleException ex) {
                model.addAttribute("error", ex.getMessage());
            }
            model.addAttribute("searched", true);
        }
        model.addAttribute("slots", slots);
        model.addAttribute("doctors", doctorService.findActive());
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("date", date);
        model.addAttribute("visitType", visitType);
        model.addAttribute("patientId", patientId);
        model.addAttribute("visitTypes", VisitType.values());
        return "receptionist/appointments/availability";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(name = "patientId", required = false) Long patientId,
                          @RequestParam(name = "doctorId", required = false) Long doctorId,
                          @RequestParam(name = "date", required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam(name = "time", required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
                          @RequestParam(name = "visitType", required = false) VisitType visitType,
                          Model model) {
        AppointmentForm form = new AppointmentForm();
        form.setPatientId(patientId);
        form.setDoctorId(doctorId);
        form.setAppointmentDate(date);
        form.setAppointmentTime(time);
        if (visitType != null) {
            form.setVisitType(visitType);
        }
        model.addAttribute("form", form);
        return formView(model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") AppointmentForm form, BindingResult result,
                         @SessionAttribute(name = AuthInterceptor.SESSION_STAFF_ID, required = false) Long staffId,
                         Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                RcptAppointment a = appointmentService.create(form, staffId);
                ra.addFlashAttribute("success", "Appointment #" + a.getId() + " created (" + a.getStatus() + ").");
                return "redirect:/receptionist/appointments/" + a.getId();
            } catch (BusinessRuleException ex) {
                FormErrors.reject(result, ex);
            }
        }
        return formView(model);
    }

    @PostMapping("/{id:\\d+}/cancel")
    public String cancel(@PathVariable("id") Long id, RedirectAttributes ra) {
        try {
            appointmentService.cancel(id);
            ra.addFlashAttribute("success", "Appointment #" + id + " was cancelled. The record is kept.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/receptionist/appointments/" + id;
    }

    private String formView(Model model) {
        model.addAttribute("doctors", doctorService.findActive());
        model.addAttribute("types", AppointmentType.values());
        model.addAttribute("visitTypes", VisitType.values());
        return "receptionist/appointments/form";
    }
}
