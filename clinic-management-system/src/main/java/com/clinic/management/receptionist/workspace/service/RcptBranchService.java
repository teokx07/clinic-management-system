package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.BranchForm;
import com.clinic.management.receptionist.workspace.dto.HoursForm;
import com.clinic.management.receptionist.workspace.entity.RcptBranchOperatingHours;
import com.clinic.management.receptionist.workspace.entity.ClinicBranch;
import com.clinic.management.receptionist.workspace.integration.AffectedAppointment;
import com.clinic.management.receptionist.workspace.integration.AppointmentGateway;
import com.clinic.management.receptionist.workspace.repository.RcptBranchOperatingHoursRepository;
import com.clinic.management.receptionist.workspace.repository.ClinicBranchRepository;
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
 * Clinic Branch Management (Receptionist).
 * The receptionist can VIEW branches, UPDATE the branch details and UPDATE the operating hours.
 * Branches cannot be created or deleted here (they are inserted manually in MySQL Workbench)
 * and the branch code can never be changed.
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

    private final ClinicBranchRepository branchRepository;
    private final RcptBranchOperatingHoursRepository hoursRepository;
    private final AppointmentGateway appointmentGateway;

    public RcptBranchService(ClinicBranchRepository branchRepository,
                         RcptBranchOperatingHoursRepository hoursRepository,
                         AppointmentGateway appointmentGateway) {
        this.branchRepository = branchRepository;
        this.hoursRepository = hoursRepository;
        this.appointmentGateway = appointmentGateway;
    }

    // ---------- view / search ----------

    @Transactional(readOnly = true)
    public List<ClinicBranch> search(String keyword, String status) {
        String kw = keyword == null ? "" : keyword.trim();
        long idMatch = kw.matches("\\d{1,18}") ? Long.parseLong(kw) : -1L;
        int activeFilter = "active".equals(status) ? 1 : "inactive".equals(status) ? 2 : 0;
        return branchRepository.search(kw, idMatch, activeFilter);
    }

    @Transactional(readOnly = true)
    public ClinicBranch get(Long id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Branch not found."));
    }

    /** For drop-down lists in other modules (e.g. the Doctor's assigned branch). */
    @Transactional(readOnly = true)
    public List<ClinicBranch> findActiveForSelect() {
        return branchRepository.findByActiveTrueOrderByBranchNameAsc();
    }

    @Transactional(readOnly = true)
    public List<ClinicBranch> findAllForSelect() {
        return branchRepository.findAll().stream()
                .sorted(Comparator.comparing(ClinicBranch::getBranchName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // ---------- update branch details ----------

    /** Updates name, phone, email, address, city, state and postcode. The branch code is never touched. */
    @Transactional
    public ClinicBranch update(Long id, BranchForm form) {
        ClinicBranch branch = get(id);
        if (!MALAYSIAN_STATES.contains(form.getState())) {
            throw new BusinessRuleException("state", "Please select a valid state.");
        }
        branch.setBranchName(form.getBranchName().trim());
        branch.setPhone(form.getPhone().trim());
        branch.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        branch.setAddress(form.getAddress().trim());
        branch.setCity(form.getCity().trim());
        branch.setState(form.getState());
        branch.setPostcode(form.getPostcode().trim());
        return branchRepository.save(branch);
    }

    // ---------- operating hours ----------

    @Transactional(readOnly = true)
    public List<RcptBranchOperatingHours> getHours(Long branchId) {
        return hoursRepository.findByBranchId(branchId).stream()
                .sorted(Comparator.comparing(RcptBranchOperatingHours::getDayOfWeek))
                .toList();
    }

    @Transactional(readOnly = true)
    public HoursForm buildHoursForm(Long branchId) {
        Map<DayOfWeek, RcptBranchOperatingHours> existing = new EnumMap<>(DayOfWeek.class);
        for (RcptBranchOperatingHours h : hoursRepository.findByBranchId(branchId)) {
            existing.put(h.getDayOfWeek(), h);
        }
        HoursForm form = new HoursForm();
        for (DayOfWeek day : DayOfWeek.values()) {
            HoursForm.HourRow row = new HoursForm.HourRow();
            row.setDayOfWeek(day);
            RcptBranchOperatingHours h = existing.get(day);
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
        ClinicBranch branch = get(branchId);
        Map<DayOfWeek, RcptBranchOperatingHours> existing = new EnumMap<>(DayOfWeek.class);
        for (RcptBranchOperatingHours h : hoursRepository.findByBranchId(branchId)) {
            existing.put(h.getDayOfWeek(), h);
        }

        List<AffectedAppointment> affected = new ArrayList<>();
        for (HoursForm.HourRow row : form.getRows()) {
            boolean closed = row.isClosed();
            LocalTime open = closed ? null : row.getOpeningTime();
            LocalTime close = closed ? null : row.getClosingTime();
            RcptBranchOperatingHours current = existing.get(row.getDayOfWeek());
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
            RcptBranchOperatingHours hours = existing.get(row.getDayOfWeek());
            if (hours == null) {
                hours = new RcptBranchOperatingHours();
                hours.setBranch(branch);
                hours.setDayOfWeek(row.getDayOfWeek());
            }
            hours.setClosed(row.isClosed());
            hours.setOpeningTime(row.isClosed() ? null : row.getOpeningTime());
            hours.setClosingTime(row.isClosed() ? null : row.getClosingTime());
            hoursRepository.save(hours);
        }
        return new HoursUpdateResult(true, List.of());
    }
}
