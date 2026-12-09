package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RcptAppointmentRepository extends JpaRepository<RcptAppointment, Long> {

    /** ids/status: 0 / allStatuses = any. Dates are inclusive. */
    @Query("""
            select a from RcptAppointment a
            where (:appointmentId = 0 or a.id = :appointmentId)
              and (:patientId = 0 or a.patientId = :patientId)
              and (:doctorId = 0 or a.doctorId = :doctorId)
              and (:branchId = 0 or a.branchId = :branchId)
              and (:allStatuses = true or a.status = :status)
              and a.appointmentDate >= :fromDate and a.appointmentDate <= :toDate
            order by a.appointmentDate desc, a.appointmentTime desc, a.id desc
            """)
    List<RcptAppointment> search(@Param("appointmentId") long appointmentId, @Param("patientId") long patientId,
                             @Param("doctorId") long doctorId, @Param("branchId") long branchId,
                             @Param("allStatuses") boolean allStatuses, @Param("status") AppointmentStatus status,
                             @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    List<RcptAppointment> findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(Long patientId);

    /** Appointments of one doctor on one date that might block the slot (filtered further in the service). */
    List<RcptAppointment> findByDoctorIdAndAppointmentDateAndStatusIn(Long doctorId, LocalDate date,
                                                                  Collection<AppointmentStatus> statuses);

    List<RcptAppointment> findByBranchIdAndAppointmentDateGreaterThanEqualAndStatusIn(Long branchId, LocalDate from,
                                                                                  Collection<AppointmentStatus> statuses);

    long countByDoctorIdAndAppointmentDateGreaterThanEqualAndStatusIn(Long doctorId, LocalDate from,
                                                                      Collection<AppointmentStatus> statuses);

    long countByStatus(AppointmentStatus status);
}
