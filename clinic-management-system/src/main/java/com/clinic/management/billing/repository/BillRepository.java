package com.clinic.management.billing.repository;

import com.clinic.management.billing.entity.Bill;
import com.clinic.management.common.enums.BillStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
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

    @Query(value = """
            SELECT *
            FROM bills
            WHERE bill_id = :billId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Bill> findByBillIdForUpdate(
            @Param("billId") Long billId
    );

    @Query("""
            SELECT b
            FROM Bill b
            JOIN FETCH b.patient p
            JOIN FETCH b.appointment a
            JOIN FETCH b.branch br
            WHERE (:billId = 0 OR b.billId = :billId)
              AND (:patientId = 0 OR p.patientId = :patientId)
              AND (:appointmentId = 0 OR a.appointmentId = :appointmentId)
              AND (:allStatuses = true OR b.paymentStatus = :status)
              AND b.createdAt >= :fromDate
              AND b.createdAt < :toDate
            ORDER BY b.createdAt DESC, b.billId DESC
            """)
    List<Bill> searchForReceptionist(
            @Param("billId") long billId,
            @Param("patientId") long patientId,
            @Param("appointmentId") long appointmentId,
            @Param("allStatuses") boolean allStatuses,
            @Param("status") BillStatus status,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate
    );

    long countByPaymentStatus(BillStatus paymentStatus);
}
