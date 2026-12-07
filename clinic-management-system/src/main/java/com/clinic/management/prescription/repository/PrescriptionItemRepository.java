
package com.clinic.management.prescription.repository;

import com.clinic.management.prescription.entity.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;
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

    @Query(value = """
            SELECT *
            FROM prescription_items
            WHERE prescription_item_id = :prescriptionItemId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<PrescriptionItem> findByIdForUpdate(
            @Param("prescriptionItemId") Long prescriptionItemId
    );
}
