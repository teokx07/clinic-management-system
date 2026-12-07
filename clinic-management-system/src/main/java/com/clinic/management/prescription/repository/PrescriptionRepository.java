
package com.clinic.management.prescription.repository;

import com.clinic.management.prescription.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrescriptionRepository
        extends JpaRepository<Prescription, Long> {

    Optional<Prescription> findByAppointmentAppointmentIdAndIsCurrentTrue(
            Long appointmentId
    );

    List<Prescription> findAllByDoctorDoctorIdAndIsCurrentTrueOrderByCreatedAtDesc(
            Long doctorId
    );

    List<Prescription> findAllByMedicalRecordMedicalRecordIdAndIsCurrentTrue(
            Long medicalRecordId
    );


    List<Prescription> findAllByAppointmentPatientPatientIdAndIsCurrentTrueOrderByCreatedAtDesc(
            Long patientId
    );

    List<Prescription> findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
            Long appointmentId
    );

}
