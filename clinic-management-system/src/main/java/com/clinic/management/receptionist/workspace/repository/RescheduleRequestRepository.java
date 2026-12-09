package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface RescheduleRequestRepository extends JpaRepository<RescheduleRequest, Long> {

    @Query("""
            select r from RescheduleRequest r
            where (:appointmentId = 0 or r.appointmentId = :appointmentId)
              and (:allStatuses = true or r.status = :status)
            order by r.createdAt desc, r.requestId desc
            """)
    List<RescheduleRequest> search(@Param("appointmentId") long appointmentId,
                                   @Param("allStatuses") boolean allStatuses,
                                   @Param("status") RescheduleStatus status);

    boolean existsByAppointmentIdAndStatus(Long appointmentId, RescheduleStatus status);

    List<RescheduleRequest> findByAppointmentIdAndStatus(Long appointmentId, RescheduleStatus status);

    @Query("""
            select r from RescheduleRequest r
            where r.status = :status
              and r.requestedDate = :date
              and (r.createdAt is null or r.createdAt > :cutoff)
            """)
    List<RescheduleRequest> findActiveReservations(@Param("status") RescheduleStatus status,
                                                   @Param("cutoff") LocalDateTime cutoff,
                                                   @Param("date") LocalDate date);
}