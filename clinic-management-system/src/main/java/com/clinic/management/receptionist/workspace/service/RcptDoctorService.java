package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.DoctorForm;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Receptionist side of Doctor Management: view, update profile, activate / deactivate. No create, no schedules. */
@Service
public class RcptDoctorService {

    private final RcptDoctorRepository doctorRepository;
    private final RcptDoctorScheduleRepository scheduleRepository;
    private final ClinicBranchRepository branchRepository;
    private final RcptAppointmentRepository appointmentRepository;

    public RcptDoctorService(RcptDoctorRepository doctorRepository, RcptDoctorScheduleRepository scheduleRepository,
                         ClinicBranchRepository branchRepository, RcptAppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.branchRepository = branchRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<RcptDoctor> search(String keyword, Long branchId, String status) {
        int filter = "active".equalsIgnoreCase(status) ? 1 : "inactive".equalsIgnoreCase(status) ? 2 : 0;
        return doctorRepository.search(keyword == null ? "" : keyword.trim(), branchId == null ? 0 : branchId, filter);
    }

    @Transactional(readOnly = true)
    public RcptDoctor get(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found."));
    }

    @Transactional(readOnly = true)
    public List<RcptDoctorSchedule> schedules(Long doctorId) {
        return scheduleRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId);
    }

    @Transactional(readOnly = true)
    public List<RcptDoctor> findActive() {
        return doctorRepository.findByActiveTrueOrderByFullNameAsc();
    }

    @Transactional(readOnly = true)
    public String branchName(Long branchId) {
        return branchRepository.findById(branchId).map(ClinicBranch::getBranchName).orElse("Branch #" + branchId);
    }

    public DoctorForm toForm(RcptDoctor d) {
        DoctorForm f = new DoctorForm();
        f.setFullName(d.getFullName());
        f.setPhone(d.getPhone());
        f.setSpecialization(d.getSpecialization());
        f.setQualification(d.getQualification());
        f.setConsultationFee(d.getConsultationFee());
        f.setBranchId(d.getBranchId());
        return f;
    }

    @Transactional
    public RcptDoctor update(Long id, DoctorForm form) {
        RcptDoctor d = get(id);
        ClinicBranch branch = branchRepository.findById(form.getBranchId())
                .orElseThrow(() -> new BusinessRuleException("branchId", "The selected branch does not exist."));
        if (!branch.isActive() && !branch.getId().equals(d.getBranchId())) {
            throw new BusinessRuleException("branchId", "The selected branch is inactive.");
        }
        d.setFullName(form.getFullName().trim());
        d.setPhone(form.getPhone().trim());
        d.setSpecialization(form.getSpecialization().trim());
        d.setQualification(form.getQualification().trim());
        d.setConsultationFee(form.getConsultationFee());
        d.setBranchId(form.getBranchId());
        return doctorRepository.save(d);
    }

    /** Returns the number of upcoming PENDING/CONFIRMED appointments still assigned (shown as a warning on deactivation). */
    @Transactional
    public long setActive(Long id, boolean active) {
        RcptDoctor d = get(id);
        if (d.isActive() == active) {
            throw new BusinessRuleException("Dr. " + d.getFullName() + " is already " + (active ? "active." : "inactive."));
        }
        d.setActive(active);
        doctorRepository.save(d);
        return active ? 0 : upcomingAppointments(id);
    }

    @Transactional(readOnly = true)
    public long upcomingAppointments(Long doctorId) {
        return appointmentRepository.countByDoctorIdAndAppointmentDateGreaterThanEqualAndStatusIn(
                doctorId, LocalDate.now(), Set.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED));
    }
}
