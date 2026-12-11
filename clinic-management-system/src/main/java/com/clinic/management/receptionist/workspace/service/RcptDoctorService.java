package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.doctor.dto.DoctorRequest;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.entity.DoctorSchedule;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.doctor.repository.DoctorScheduleRepository;
import com.clinic.management.doctor.service.DoctorService;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.DoctorForm;
import com.clinic.management.receptionist.workspace.security.BranchScope;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Receptionist side of Doctor Management. Uses the team's real doctors / doctor_schedules tables
 * (via DoctorService), so booking, reschedules and the doctor's own pages see every change.
 * Receptionists can view, update the profile, and activate / deactivate. Schedules are read-only here.
 */
@Service
public class RcptDoctorService {

    private final BranchScope scope;

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorService doctorService;
    private final AppointmentRepository appointmentRepository;

    public RcptDoctorService(DoctorRepository doctorRepository, DoctorScheduleRepository scheduleRepository,
                             DoctorService doctorService, AppointmentRepository appointmentRepository,
                             BranchScope scope) {
        this.scope = scope;
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.doctorService = doctorService;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> search(String keyword, Long branchId, String status) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        return doctorRepository.findAll().stream()
                .filter(d -> scope.allows(d.getBranch().getBranchId()))
                .filter(d -> branchId == null || branchId == 0 || d.getBranch().getBranchId().equals(branchId))
                .filter(d -> !"active".equalsIgnoreCase(status) || d.isActive())
                .filter(d -> !"inactive".equalsIgnoreCase(status) || !d.isActive())
                .filter(d -> k.isEmpty()
                        || d.getFullName().toLowerCase().contains(k)
                        || (d.getSpecialisation() != null && d.getSpecialisation().toLowerCase().contains(k))
                        || String.valueOf(d.getDoctorId()).equals(k))
                .sorted(Comparator.comparing(Doctor::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse get(Long id) {
        return doctorRepository.findById(id)
                .filter(d -> scope.allows(d.getBranch().getBranchId())).map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found."));
    }

    /** All schedule rows of a doctor (active and inactive), read-only. */
    @Transactional(readOnly = true)
    public List<DoctorSchedule> schedules(Long doctorId) {
        return scheduleRepository.findAll().stream()
                .filter(s -> s.getDoctor().getDoctorId().equals(doctorId))
                .sorted(Comparator.comparing(DoctorSchedule::getDayOfWeek)
                        .thenComparing(DoctorSchedule::getStartTime))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> findActive() {
        return doctorRepository.findAll().stream().filter(Doctor::isActive)
                .filter(d -> scope.allows(d.getBranch().getBranchId()))
                .sorted(Comparator.comparing(Doctor::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse).toList();
    }

    public DoctorForm toForm(DoctorResponse d) {
        DoctorForm f = new DoctorForm();
        f.setFullName(d.fullName());
        f.setPhone(d.phone());
        f.setSpecialisation(d.specialisation());
        f.setQualification(d.qualification());
        f.setBranchId(d.branchId());
        return f;
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorForm form) {
        DoctorResponse current = get(id);
        try {
            return doctorService.updateDoctor(id, new DoctorRequest(
                    current.userAccountId(), current.branchId(), form.getFullName().trim(),
                    form.getPhone().trim(), form.getQualification().trim(),
                    form.getSpecialisation() == null ? null : form.getSpecialisation().trim()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BusinessRuleException(ex.getMessage());
        }
    }

    /** Returns the number of upcoming CONFIRMED appointments still assigned (shown as a warning on deactivation). */
    @Transactional
    public long setActive(Long id, boolean active) {
        get(id);
        try {
            if (active) {
                doctorService.reactivateDoctor(id);
                return 0;
            }
            doctorService.deactivateDoctor(id);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BusinessRuleException(ex.getMessage());
        }
        return upcomingAppointments(id);
    }

    @Transactional(readOnly = true)
    public long upcomingAppointments(Long doctorId) {
        LocalDate today = LocalDate.now();
        return appointmentRepository.searchForReceptionist(0, 0, doctorId, 0, false,
                AppointmentStatus.CONFIRMED, today, today.plusYears(5)).size();
    }

    private DoctorResponse toResponse(Doctor d) {
        return new DoctorResponse(d.getDoctorId(), d.getUserAccount().getUserAccountId(),
                d.getUserAccount().getEmail(), d.getBranch().getBranchId(), d.getBranch().getBranchName(),
                d.getFullName(), d.getPhone(), d.getQualification(), d.getSpecialisation(), d.isActive());
    }
}
