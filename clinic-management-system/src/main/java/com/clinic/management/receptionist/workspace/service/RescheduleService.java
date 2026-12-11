package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.dto.AppointmentRescheduleRequest;
import com.clinic.management.appointment.dto.AppointmentResponse;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.entity.AppointmentHistory;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.common.enums.AppointmentHistoryAction;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.RescheduleRow;
import com.clinic.management.receptionist.workspace.dto.RescheduleForm;
import com.clinic.management.receptionist.workspace.repository.RcptRescheduleHistoryRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

/**
 * Reschedules work exactly like the patient's: the appointment is moved immediately through the team's
 * AppointmentService (same 24-hour rule, doctor schedule, branch hours, clash check, history row and
 * e-mail to the patient). The Reschedules page lists the RESCHEDULED rows of the team's appointment_history.
 */
@Service
public class RescheduleService {

    private final AppointmentService appointmentService;
    private final AppointmentRepository appointmentRepository;
    private final RcptRescheduleHistoryRepository historyRepository;
    private final com.clinic.management.receptionist.workspace.security.BranchScope scope;

    public RescheduleService(AppointmentService appointmentService,
                             AppointmentRepository appointmentRepository,
                             RcptRescheduleHistoryRepository historyRepository,
                             com.clinic.management.receptionist.workspace.security.BranchScope scope) {
        this.scope = scope;
        this.appointmentService = appointmentService;
        this.appointmentRepository = appointmentRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public List<RescheduleRow> search(Long appointmentId) {
        return historyRepository.search(AppointmentHistoryAction.RESCHEDULED,
                appointmentId == null ? 0 : appointmentId).stream()
                .filter(h -> scope.allows(h.getAppointment().getBranch().getBranchId()))
                .map(this::row).toList();
    }

    @Transactional(readOnly = true)
    public RescheduleRow get(Long id) {
        AppointmentHistory h = historyRepository.findById(id)
                .filter(x -> x.getActionType() == AppointmentHistoryAction.RESCHEDULED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reschedule record not found."));
        scope.require(h.getAppointment().getBranch().getBranchId());
        return row(h);
    }

    /** Used to pre-fill the form (current visit type) and show the current slot. */
    @Transactional(readOnly = true)
    public Appointment findAppointment(Long id) {
        return id == null ? null : appointmentRepository.findById(id)
                .filter(a -> scope.allows(a.getBranch().getBranchId())).orElse(null);
    }

    public AppointmentResponse reschedule(UserAccount actor, RescheduleForm f) {
        try {
            return appointmentService.rescheduleAppointment(f.getAppointmentId(),
                    new AppointmentRescheduleRequest(f.getProposedDate(), f.getProposedTime(),
                            f.getVisitType(), f.getReason().trim()),
                    actor);
        } catch (EntityNotFoundException | AccessDeniedException ex) {
            throw new BusinessRuleException("appointmentId", ex.getMessage());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            String m = ex.getMessage() == null ? "The appointment could not be rescheduled." : ex.getMessage();
            String lower = m.toLowerCase(Locale.ROOT);
            if (lower.startsWith("only confirmed") || lower.contains("appointment not found")) {
                throw new BusinessRuleException("appointmentId", m);
            }
            if (lower.contains("24 hours") || lower.contains("inactive")) {
                throw new BusinessRuleException(m);
            }
            if (lower.contains("date")) {
                throw new BusinessRuleException("proposedDate", m);
            }
            throw new BusinessRuleException("proposedTime", m);
        }
    }

    private RescheduleRow row(AppointmentHistory h) {
        Appointment a = h.getAppointment();
        return new RescheduleRow(h, a, a.getPatient().getFullName(), a.getDoctor().getFullName());
    }
}
