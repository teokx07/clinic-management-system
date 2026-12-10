package com.clinic.management.appointment.repository;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.doctor.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    List<Appointment> findAllByBranchBranchIdAndAppointmentDateOrderByStartTimeAsc(
            Long branchId,
            LocalDate appointmentDate
    );

    List<Appointment> findAllByPatientOrderByAppointmentDateDescStartTimeDesc(
            Patient patient
    );

    List<Appointment> findAllByDoctorAndAppointmentDateOrderByStartTimeAsc(
            Doctor doctor,
            LocalDate appointmentDate
    );

    List<Appointment> findAllByDoctorAndAppointmentDateAndStatusInOrderByStartTimeAsc(
            Doctor doctor,
            LocalDate appointmentDate,
            List<AppointmentStatus> statuses
    );

    List<Appointment> findAllByPatientAndStatusOrderByAppointmentDateDescStartTimeDesc(
            Patient patient,
            AppointmentStatus status
    );

    Optional<Appointment> findByAppointmentIdAndPatient(
            Long appointmentId,
            Patient patient
    );

    Optional<Appointment> findByAppointmentIdAndDoctor(
            Long appointmentId,
            Doctor doctor
    );

    List<Appointment> findAllByAppointmentDateAndStatus(
            LocalDate appointmentDate,
            AppointmentStatus status
    );

    List<Appointment> findAllByDoctorAndAppointmentDateAndStatusIn(
            Doctor doctor,
            LocalDate appointmentDate,
            List<AppointmentStatus> statuses
    );

    List<Appointment> findAllByDoctorAndAppointmentDateBetweenAndStatusOrderByAppointmentDateAscStartTimeAsc(
            Doctor doctor,
            LocalDate fromDate,
            LocalDate toDate,
            AppointmentStatus status
    );

    boolean existsByPatientPatientIdAndDoctorDoctorId(
            Long patientId,
            Long doctorId
    );

    @Query("""
            SELECT a
            FROM Appointment a
            JOIN FETCH a.patient p
            JOIN FETCH a.doctor d
            JOIN FETCH a.branch b
            WHERE a.status = :status
            AND a.reminderSentAt IS NULL
            AND p.emailNotificationsEnabled = true
            AND (
                a.appointmentDate < :cutoffDate
                OR (
                    a.appointmentDate = :cutoffDate
                    AND a.startTime <= :cutoffTime
                )
            )
            AND (
                a.appointmentDate > :currentDate
                OR (
                    a.appointmentDate = :currentDate
                    AND a.startTime > :currentTime
                )
            )
            """)
    List<Appointment> findAppointmentsDueForReminder(
            @Param("status") AppointmentStatus status,
            @Param("cutoffDate") LocalDate cutoffDate,
            @Param("cutoffTime") LocalTime cutoffTime,
            @Param("currentDate") LocalDate currentDate,
            @Param("currentTime") LocalTime currentTime
    );

    @Query(value = """
            SELECT *
            FROM appointments
            WHERE appointment_id = :appointmentId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Appointment> findByAppointmentIdForUpdate(
            @Param("appointmentId") Long appointmentId
    );

    @Query("""
            SELECT a
            FROM Appointment a
            JOIN FETCH a.patient p
            JOIN FETCH a.doctor d
            JOIN FETCH a.branch b
            LEFT JOIN FETCH a.createdByAccount c
            WHERE (:appointmentId = 0 OR a.appointmentId = :appointmentId)
              AND (:patientId = 0 OR p.patientId = :patientId)
              AND (:doctorId = 0 OR d.doctorId = :doctorId)
              AND (:branchId = 0 OR b.branchId = :branchId)
              AND (:allStatuses = true OR a.status = :status)
              AND a.appointmentDate BETWEEN :fromDate AND :toDate
            ORDER BY a.appointmentDate DESC, a.startTime DESC, a.appointmentId DESC
            """)
    List<Appointment> searchForReceptionist(
            @Param("appointmentId") long appointmentId,
            @Param("patientId") long patientId,
            @Param("doctorId") long doctorId,
            @Param("branchId") long branchId,
            @Param("allStatuses") boolean allStatuses,
            @Param("status") AppointmentStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    long countByStatus(AppointmentStatus status);
}