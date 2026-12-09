package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;
import com.clinic.management.receptionist.workspace.entity.RescheduleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RescheduleRequestRepository extends JpaRepository<RescheduleRequest, Long> {

    /** appointmentId 0 = any; allStatuses = true ignores status. Newest first. */
    @Query("""
            select r from RescheduleRequest r
            where (:appointmentId = 0 or r.appointmentId = :appointmentId)
              and (:allStatuses = true or r.status = :status)
            order by r.requestedAt desc, r.id desc
            """)
    List<RescheduleRequest> search(@Param("appointmentId") long appointmentId,
                                   @Param("allStatuses") boolean allStatuses,
                                   @Param("status") RescheduleStatus status);

    boolean existsByAppointmentIdAndStatus(Long appointmentId, RescheduleStatus status);

    List<RescheduleRequest> findByAppointmentIdAndStatus(Long appointmentId, RescheduleStatus status);

    /** Pending requests whose 30-minute reservation has run out: they become EXPIRED. */
    List<RescheduleRequest> findByStatusAndReservationExpiresAtLessThanEqual(RescheduleStatus status, LocalDateTime now);

    /** Pending requests that still hold a reserved slot on the given date. */
    @Query("""
            select r from RescheduleRequest r
            where r.status = :status and r.reservationExpiresAt > :now and r.proposedDate = :date
            """)
    List<RescheduleRequest> findActiveReservations(@Param("status") RescheduleStatus status,
                                                   @Param("now") LocalDateTime now,
                                                   @Param("date") LocalDate date);
}
