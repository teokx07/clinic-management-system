
package com.clinic.management.medication.repository;

import com.clinic.management.medication.entity.MedicationInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MedicationInventoryRepository
        extends JpaRepository<MedicationInventory, Long> {

    List<MedicationInventory>
    findAllByBranchBranchIdAndMedicationMedicationIdAndQuantityAvailableGreaterThanOrderByExpiryDateAsc(
            Long branchId,
            Long medicationId,
            Integer quantity
    );

    List<MedicationInventory>
    findAllByBranchBranchIdOrderByExpiryDateAsc(Long branchId);

    List<MedicationInventory>
    findAllByBranchBranchIdAndMedicationMedicationIdOrderByExpiryDateAsc(
            Long branchId,
            Long medicationId
    );

    Optional<MedicationInventory> findByInventoryIdAndBranchBranchId(
            Long inventoryId,
            Long branchId
    );

    @Query(value = """
            SELECT *
            FROM medication_inventory
            WHERE inventory_id = :inventoryId
            AND branch_id = :branchId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<MedicationInventory> findByIdAndBranchForUpdate(
            @Param("inventoryId") Long inventoryId,
            @Param("branchId") Long branchId
    );

    @Query(value = """
            SELECT *
            FROM medication_inventory
            WHERE branch_id = :branchId
            AND medication_id = :medicationId
            AND expiry_date >= :today
            AND quantity_available > 0
            ORDER BY expiry_date ASC, inventory_id ASC
            FOR UPDATE
            """, nativeQuery = true)
    List<MedicationInventory> findEligibleBatchesForUpdate(
            @Param("branchId") Long branchId,
            @Param("medicationId") Long medicationId,
            @Param("today") LocalDate today
    );
}
