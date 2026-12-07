package com.clinic.management.clinicaltest.repository;

import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.common.enums.ClinicalTestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderedTestRepository
        extends JpaRepository<OrderedTest, Long> {

    List<OrderedTest> findAllByAppointmentAppointmentIdOrderByCreatedAtAsc(
            Long appointmentId
    );

    List<OrderedTest> findAllByAppointmentAppointmentIdAndTestStatus(
            Long appointmentId,
            ClinicalTestStatus testStatus
    );

    List<OrderedTest> findAllByMedicalRecordMedicalRecordIdOrderByCreatedAtAsc(
            Long medicalRecordId
    );

    List<OrderedTest> findAllByMedicalRecordMedicalRecordIdAndTestStatus(
            Long medicalRecordId,
            ClinicalTestStatus testStatus
    );

    boolean existsByMedicalRecordMedicalRecordIdAndTestStatus(
            Long medicalRecordId,
            ClinicalTestStatus testStatus
    );

    boolean existsByMedicalRecordMedicalRecordIdAndTestStatusNot(
            Long medicalRecordId,
            ClinicalTestStatus testStatus
    );

    Optional<OrderedTest> findByOrderedTestIdAndBranchBranchId(
            Long orderedTestId,
            Long branchId
    );

    List<OrderedTest> findAllByBranchBranchIdOrderByCreatedAtAsc(Long branchId);

    List<OrderedTest> findAllByTestStatusOrderByCreatedAtAsc(
            ClinicalTestStatus testStatus
    );
}