
package com.clinic.management.prescription.repository;

import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.prescription.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrescriptionRepository
        extends JpaRepository<Prescription, Long> {

    Optional<Prescription> findByAppointmentAppointmentIdAndCurrentTrue(
            Long appointmentId
    );

    List<Prescription> findAllByDoctorDoctorIdAndCurrentTrueOrderByCreatedAtDesc(
            Long doctorId
    );

    List<Prescription> findAllByMedicalRecordMedicalRecordIdAndCurrentTrue(
            Long medicalRecordId
    );


    List<Prescription> findAllByAppointmentPatientPatientIdAndCurrentTrueOrderByCreatedAtDesc(
            Long patientId
    );

    List<Prescription> findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
            Long appointmentId
    );

    List<Prescription>
    findAllByAppointmentBranchBranchIdAndCurrentTrueAndPrescriptionStatusOrderByCreatedAtAsc(
            Long branchId,
            PrescriptionStatus prescriptionStatus
    );

}
