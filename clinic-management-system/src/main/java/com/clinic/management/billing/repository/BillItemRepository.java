
package com.clinic.management.billing.repository;

import com.clinic.management.billing.entity.BillItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BillItemRepository extends JpaRepository<BillItem, Long> {

    List<BillItem> findAllByBillBillIdOrderByCreatedAtAsc(Long billId);

    boolean existsByOrderedTestOrderedTestId(Long orderedTestId);

    boolean existsByDispensingRecordDispensingRecordId(
            Long dispensingRecordId
    );
}
