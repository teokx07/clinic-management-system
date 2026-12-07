package com.clinic.management.medication.repository;

import com.clinic.management.medication.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findAllByBranchBranchIdOrderByCreatedAtDesc(Long branchId);

    List<StockMovement> findAllByInventoryInventoryIdOrderByCreatedAtDesc(Long inventoryId);
}
