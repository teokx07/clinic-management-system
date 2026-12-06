
package com.clinic.management.prescription.repository;

import com.clinic.management.prescription.entity.PrescriptionItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrescriptionItemRepository
        extends JpaRepository<PrescriptionItem, Long> {

    List<PrescriptionItem> findAllByPrescriptionPrescriptionId(
            Long prescriptionId
    );

    Optional<PrescriptionItem>
    findByPrescriptionItemIdAndPrescriptionPrescriptionId(
            Long prescriptionItemId,
            Long prescriptionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT item
            FROM PrescriptionItem item
            WHERE item.prescriptionItemId = :prescriptionItemId
            """)
    Optional<PrescriptionItem> findByIdForUpdate(
            @Param("prescriptionItemId") Long prescriptionItemId
    );
}
