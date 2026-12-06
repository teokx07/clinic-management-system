
package com.clinic.management.medication.repository;

import com.clinic.management.medication.entity.MedicationInventory;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT inventory
            FROM MedicationInventory inventory
            WHERE inventory.inventoryId = :inventoryId
            AND inventory.branch.branchId = :branchId
            """)
    Optional<MedicationInventory> findByIdAndBranchForUpdate(
            @Param("inventoryId") Long inventoryId,
            @Param("branchId") Long branchId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT inventory
            FROM MedicationInventory inventory
            WHERE inventory.branch.branchId = :branchId
            AND inventory.medication.medicationId = :medicationId
            AND inventory.expiryDate >= :today
            AND inventory.quantityAvailable > 0
            ORDER BY inventory.expiryDate ASC, inventory.inventoryId ASC
            """)
    List<MedicationInventory> findEligibleBatchesForUpdate(
            @Param("branchId") Long branchId,
            @Param("medicationId") Long medicationId,
            @Param("today") LocalDate today
    );
}
