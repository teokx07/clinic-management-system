
package com.clinic.management.billing.repository;

import com.clinic.management.billing.entity.Bill;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BillRepository extends JpaRepository<Bill, Long> {

    Optional<Bill> findByAppointmentAppointmentId(Long appointmentId);

    Optional<Bill> findByBillNumber(String billNumber);

    List<Bill> findAllByPatientPatientIdOrderByCreatedAtDesc(
            Long patientId
    );

    List<Bill> findAllByBranchBranchIdOrderByCreatedAtDesc(
            Long branchId
    );

    boolean existsByAppointmentAppointmentId(Long appointmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT bill
            FROM Bill bill
            WHERE bill.billId = :billId
            """)
    Optional<Bill> findByBillIdForUpdate(
            @Param("billId") Long billId
    );
}
