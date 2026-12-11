package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.appointment.entity.AppointmentHistory;
import com.clinic.management.common.enums.AppointmentHistoryAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/** Read-only view of the team's appointment_history table, limited to reschedules. */
@Repository
public interface RcptRescheduleHistoryRepository extends JpaRepository<AppointmentHistory, Long> {

    @Query("select h from AppointmentHistory h join fetch h.appointment a "
            + "where h.actionType = :action and (:appointmentId = 0 or a.appointmentId = :appointmentId) "
            + "order by h.appointmentHistoryId desc")
    List<AppointmentHistory> search(@Param("action") AppointmentHistoryAction action,
                                    @Param("appointmentId") long appointmentId);

    long countByActionTypeAndChangedAtGreaterThanEqual(AppointmentHistoryAction action, LocalDateTime from);
}
