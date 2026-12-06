
package com.clinic.management.appointment.repository;

import com.clinic.management.appointment.entity.AppointmentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentHistoryRepository
        extends JpaRepository<AppointmentHistory, Long> {

    List<AppointmentHistory> findAllByAppointmentAppointmentIdOrderByChangedAtDesc(
            Long appointmentId
    );
}
