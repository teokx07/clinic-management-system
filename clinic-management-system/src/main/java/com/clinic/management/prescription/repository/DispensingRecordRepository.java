
package com.clinic.management.prescription.repository;

import com.clinic.management.prescription.entity.DispensingRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DispensingRecordRepository
        extends JpaRepository<DispensingRecord, Long> {

    List<DispensingRecord>
    findAllByPrescriptionItemPrescriptionItemIdOrderByDispensedAtAsc(
            Long prescriptionItemId
    );

    List<DispensingRecord>
    findAllByReceptionistReceptionistIdOrderByDispensedAtDesc(
            Long receptionistId
    );

    @Query("""
            SELECT COALESCE(SUM(record.quantityDispensed), 0)
            FROM DispensingRecord record
            WHERE record.prescriptionItem.prescriptionItemId = :prescriptionItemId
            """)
    Long getTotalQuantityDispensed(
            @Param("prescriptionItemId") Long prescriptionItemId
    );

    List<DispensingRecord>
    findAllByBranchBranchIdOrderByDispensedAtDesc(Long branchId);

    @Query("""
            SELECT record
            FROM DispensingRecord record
            WHERE record.prescriptionItem.prescription.appointment.appointmentId = :appointmentId
            ORDER BY record.dispensedAt ASC
            """)
    List<DispensingRecord> findAllByAppointmentId(
            @Param("appointmentId") Long appointmentId
    );
}
