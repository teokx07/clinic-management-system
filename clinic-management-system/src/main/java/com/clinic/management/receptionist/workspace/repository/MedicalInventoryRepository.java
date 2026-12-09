package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.MedicalInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MedicalInventoryRepository extends JpaRepository<MedicalInventory, Long> {

    /**
     * branchId 0 = any; activeFilter 0/1/2 = all/active/inactive; category "" = any;
     * stockFilter: 0 = all, 1 = low stock (quantity <= reorder level);
     * expiryFilter: 0 = all, 1 = expired (before today), 2 = expiring on or before soonDate (not yet expired).
     */
    @Query("""
            select i from MedicalInventory i
            where (:branchId = 0 or i.branchId = :branchId)
              and (:activeFilter = 0 or (:activeFilter = 1 and i.active = true) or (:activeFilter = 2 and i.active = false))
              and (:category = '' or lower(i.itemCategory) = lower(:category))
              and (:keyword = '' or lower(i.itemName) like lower(concat('%', :keyword, '%')) or str(i.id) = :keyword)
              and (:stockFilter = 0 or i.quantityInStock <= i.reorderLevel)
              and (:expiryFilter = 0
                   or (:expiryFilter = 1 and i.expiryDate is not null and i.expiryDate < :today)
                   or (:expiryFilter = 2 and i.expiryDate is not null and i.expiryDate >= :today and i.expiryDate <= :soonDate))
            order by i.itemName asc
            """)
    List<MedicalInventory> search(@Param("keyword") String keyword, @Param("branchId") long branchId,
                                  @Param("activeFilter") int activeFilter, @Param("category") String category,
                                  @Param("stockFilter") int stockFilter, @Param("expiryFilter") int expiryFilter,
                                  @Param("today") LocalDate today, @Param("soonDate") LocalDate soonDate);

    @Query("select distinct i.itemCategory from MedicalInventory i order by i.itemCategory")
    List<String> findCategories();
}
