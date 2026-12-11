package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.BranchForm;
import com.clinic.management.receptionist.workspace.dto.HoursForm;
import com.clinic.management.branch.dto.BranchRequest;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.entity.BranchOperatingHours;
import com.clinic.management.branch.repository.BranchOperatingHoursRepository;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.branch.service.BranchService;
import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.receptionist.workspace.dto.BranchOption;
import com.clinic.management.receptionist.workspace.integration.AffectedAppointment;
import com.clinic.management.receptionist.workspace.integration.AppointmentGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Clinic Branch Management (Receptionist), working on the team's real tables
 * (branches, branch_operating_hours) so booking, doctors and inventory all see the same data.
 * The receptionist can VIEW branches, UPDATE the branch details and UPDATE the operating hours.
 * Branches cannot be created or deleted here.
 */
@Service
public class RcptBranchService {

    /** Result of saving operating hours. When {@code saved} is false the user must confirm first. */
    public record HoursUpdateResult(boolean saved, List<AffectedAppointment> affected) {
    }

    public static final List<String> MALAYSIAN_STATES = List.of(
            "Johor", "Kedah", "Kelantan", "Melaka", "Negeri Sembilan", "Pahang", "Perak", "Perlis",
            "Pulau Pinang", "Sabah", "Sarawak", "Selangor", "Terengganu",
            "Wilayah Persekutuan Kuala Lumpur", "Wilayah Persekutuan Labuan", "Wilayah Persekutuan Putrajaya");

    private final BranchRepository branchRepository;
    private final BranchOperatingHoursRepository hoursRepository;
    private final BranchService branchService;
    private final AppointmentGateway appointmentGateway;
    private final com.clinic.management.receptionist.workspace.security.BranchScope scope;

    public RcptBranchService(BranchRepository branchRepository,
                             BranchOperatingHoursRepository hoursRepository,
                             BranchService branchService,
                             AppointmentGateway appointmentGateway,
                             com.clinic.management.receptionist.workspace.security.BranchScope scope) {
        this.scope = scope;
        this.branchRepository = branchRepository;
        this.hoursRepository = hoursRepository;
        this.branchService = branchService;
        this.appointmentGateway = appointmentGateway;
    }

    // ---------- view / search ----------

    @Transactional(readOnly = true)
    public List<Branch> search(String keyword, String status) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return branchRepository.findAll().stream()
                .filter(b -> scope.allows(b.getBranchId()))
                .filter(b -> kw.isEmpty()
                        || String.valueOf(b.getBranchId()).equals(kw)
                        || (b.getBranchName() != null && b.getBranchName().toLowerCase(Locale.ROOT).contains(kw))
                        || (b.getCity() != null && b.getCity().toLowerCase(Locale.ROOT).contains(kw))
                        || (b.getState() != null && b.getState().toLowerCase(Locale.ROOT).contains(kw))
                        || (b.getEmail() != null && b.getEmail().toLowerCase(Locale.ROOT).contains(kw)))
                .filter(b -> switch (status == null ? "all" : status) {
                    case "active" -> b.isActive();
                    case "inactive" -> !b.isActive();
                    default -> true;
                })
                .sorted(Comparator.comparing(Branch::getBranchId))
                .toList();
    }

    @Transactional(readOnly = true)
    public Branch get(Long id) {
        Branch b = branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Branch not found."));
        scope.require(b.getBranchId());
        return b;
    }

    /** For drop-down lists in other modules (e.g. the Doctor's assigned branch). */
    @Transactional(readOnly = true)
    public List<BranchOption> findActiveForSelect() {
        return branchRepository.findAll().stream()
                .filter(b -> scope.allows(b.getBranchId()))
                .filter(Branch::isActive)
                .sorted(Comparator.comparing(Branch::getBranchName, String.CASE_INSENSITIVE_ORDER))
                .map(b -> new BranchOption(b.getBranchId(), b.getBranchName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BranchOption> findAllForSelect() {
        return branchRepository.findAll().stream()
                .filter(b -> scope.allows(b.getBranchId()))
                .sorted(Comparator.comparing(Branch::getBranchName, String.CASE_INSENSITIVE_ORDER))
                .map(b -> new BranchOption(b.getBranchId(), b.getBranchName()))
                .toList();
    }

    // ---------- update branch details ----------

    /** Updates name, phone, email, address, city, state, postcode and consultation fee. */
    @Transactional
    public Branch update(Long id, BranchForm form) {
        get(id);
        if (!MALAYSIAN_STATES.contains(form.getState())) {
            throw new BusinessRuleException("state", "Please select a valid state.");
        }
        try {
            branchService.updateBranch(id, new BranchRequest(
                    form.getBranchName(), form.getPhone(), form.getEmail(), form.getAddress(),
                    form.getCity(), form.getState(), form.getPostcode(), form.getConsultationFee()));
        } catch (IllegalArgumentException ex) {
            String m = ex.getMessage() == null ? "Branch could not be saved." : ex.getMessage();
            String lower = m.toLowerCase(Locale.ROOT);
            if (lower.contains("email")) {
                throw new BusinessRuleException("email", m);
            }
            if (lower.contains("branch name") || lower.contains("this name")) {
                throw new BusinessRuleException("branchName", m);
            }
            throw new BusinessRuleException(m);
        }
        return get(id);
    }

    // ---------- operating hours ----------

    @Transactional(readOnly = true)
    public List<BranchOperatingHours> getHours(Long branchId) {
        return hoursRepository.findAllByBranch(get(branchId)).stream()
                .sorted(Comparator.comparing(BranchOperatingHours::getDayOfWeek))
                .toList();
    }

    @Transactional(readOnly = true)
    public HoursForm buildHoursForm(Long branchId) {
        Map<DayOfWeek, BranchOperatingHours> existing = existingHours(get(branchId));
        HoursForm form = new HoursForm();
        for (DayOfWeek day : DayOfWeek.values()) {
            HoursForm.HourRow row = new HoursForm.HourRow();
            row.setDayOfWeek(day);
            BranchOperatingHours h = existing.get(day);
            if (h == null) {
                row.setClosed(true);
            } else {
                row.setClosed(h.isClosed());
                row.setOpeningTime(h.getOpeningTime());
                row.setClosingTime(h.getClosingTime());
            }
            form.getRows().add(row);
        }
        return form;
    }

    private Map<DayOfWeek, BranchOperatingHours> existingHours(Branch branch) {
        Map<DayOfWeek, BranchOperatingHours> existing = new EnumMap<>(DayOfWeek.class);
        for (BranchOperatingHours h : hoursRepository.findAllByBranch(branch)) {
            existing.put(DayOfWeek.valueOf(h.getDayOfWeek().name()), h);
        }
        return existing;
    }

    /**
     * Field-level checks for the hours form. Returns a map of field path -> message
     * (e.g. "rows[2].closingTime"). Throws if the form does not contain each weekday exactly once.
     */
    public Map<String, String> validateHours(HoursForm form) {
        List<HoursForm.HourRow> rows = form.getRows();
        Set<DayOfWeek> seen = EnumSet.noneOf(DayOfWeek.class);
        if (rows == null || rows.size() != 7) {
            throw new BusinessRuleException("Invalid operating hours submission. Please reload the page and try again.");
        }
        Map<String, String> problems = new LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            HoursForm.HourRow row = rows.get(i);
            if (row == null || row.getDayOfWeek() == null || !seen.add(row.getDayOfWeek())) {
                throw new BusinessRuleException("Invalid operating hours submission. Please reload the page and try again.");
            }
            if (row.isClosed()) {
                continue;
            }
            if (row.getOpeningTime() == null) {
                problems.put("rows[" + i + "].openingTime", "Opening time is required.");
            }
            if (row.getClosingTime() == null) {
                problems.put("rows[" + i + "].closingTime", "Closing time is required.");
            }
            if (row.getOpeningTime() != null && row.getClosingTime() != null
                    && !row.getOpeningTime().isBefore(row.getClosingTime())) {
                problems.put("rows[" + i + "].closingTime", "Closing time must be after opening time.");
            }
        }
        return problems;
    }

    /**
     * Saves the hours (open / closed per day, opening and closing times). If the change would affect
     * existing appointments (reported by the appointment module through {@link AppointmentGateway})
     * nothing is saved until the user ticks the confirm box.
     */
    @Transactional
    public HoursUpdateResult updateHours(Long branchId, HoursForm form) {
        Branch branch = get(branchId);
        Map<DayOfWeek, BranchOperatingHours> existing = existingHours(branch);

        List<AffectedAppointment> affected = new ArrayList<>();
        for (HoursForm.HourRow row : form.getRows()) {
            boolean closed = row.isClosed();
            LocalTime open = closed ? null : row.getOpeningTime();
            LocalTime close = closed ? null : row.getClosingTime();
            BranchOperatingHours current = existing.get(row.getDayOfWeek());
            boolean changed = current == null
                    || current.isClosed() != closed
                    || !Objects.equals(current.getOpeningTime(), open)
                    || !Objects.equals(current.getClosingTime(), close);
            if (changed) {
                affected.addAll(appointmentGateway.findAffectedByHoursChange(
                        branchId, row.getDayOfWeek(), open, close, closed));
            }
        }
        if (!affected.isEmpty() && !form.isConfirmAffected()) {
            return new HoursUpdateResult(false, affected);
        }

        for (HoursForm.HourRow row : form.getRows()) {
            BranchOperatingHours hours = existing.get(row.getDayOfWeek());
            if (hours == null) {
                hours = new BranchOperatingHours();
                hours.setBranch(branch);
                hours.setDayOfWeek(ClinicDayOfWeek.valueOf(row.getDayOfWeek().name()));
            }
            hours.setClosed(row.isClosed());
            hours.setOpeningTime(row.isClosed() ? null : row.getOpeningTime());
            hours.setClosingTime(row.isClosed() ? null : row.getClosingTime());
            hoursRepository.save(hours);
        }
        return new HoursUpdateResult(true, List.of());
    }
}
