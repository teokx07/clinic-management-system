
package com.clinic.management.appointment.repository;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.doctor.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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

    boolean existsByPatientPatientIdAndDoctorDoctorId(
            Long patientId,
            Long doctorId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT appointment
            FROM Appointment appointment
            WHERE appointment.appointmentId = :appointmentId
            """)
    Optional<Appointment> findByAppointmentIdForUpdate(
            @Param("appointmentId") Long appointmentId
    );
}
