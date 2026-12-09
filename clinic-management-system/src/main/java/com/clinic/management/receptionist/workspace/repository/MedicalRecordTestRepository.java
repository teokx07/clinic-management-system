package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.MedicalRecordTest;
import com.clinic.management.receptionist.workspace.entity.TestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicalRecordTestRepository extends JpaRepository<MedicalRecordTest, Long> {

    /** medicalRecordId / testTypeId: 0 = any. */
    @Query("""
            select t from MedicalRecordTest t
            where (:medicalRecordId = 0 or t.medicalRecordId = :medicalRecordId)
              and (:testTypeId = 0 or t.clinicalTestTypeId = :testTypeId)
              and (:allStatuses = true or t.status = :status)
            order by t.createdAt desc, t.id desc
            """)
    List<MedicalRecordTest> search(@Param("medicalRecordId") long medicalRecordId,
                                   @Param("testTypeId") long testTypeId,
                                   @Param("allStatuses") boolean allStatuses,
                                   @Param("status") TestStatus status);

    long countByStatus(TestStatus status);
}
