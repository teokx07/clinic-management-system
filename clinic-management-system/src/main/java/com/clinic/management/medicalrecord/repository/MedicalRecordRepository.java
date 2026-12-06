
package com.clinic.management.medicalrecord.repository;

import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicalRecordRepository
        extends JpaRepository<MedicalRecord, Long> {

    @Query("""
            SELECT mr
            FROM MedicalRecord mr
            WHERE mr.appointment.appointmentId = :appointmentId
              AND mr.current = true
            """)
    Optional<MedicalRecord> findCurrentRecordByAppointmentId(
            @Param("appointmentId") Long appointmentId
    );

    List<MedicalRecord> findAllByPatientOrderByCreatedAtDesc(
            Patient patient
    );

    List<MedicalRecord> findAllByPatientAndIsCurrentTrueOrderByCreatedAtDesc(
            Patient patient
    );

    List<MedicalRecord> findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
            Long appointmentId
    );
}
