package com.clinic.management.payment.repository;

import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findAllByBillBillIdOrderByCreatedAtDesc(Long billId);

    Optional<Payment> findByReceiptNumber(String receiptNumber);

    boolean existsByBillBillIdAndPaymentStatus(
            Long billId,
            PaymentStatus paymentStatus
    );

    Optional<Payment> findByBillBillIdAndPaymentStatus(
            Long billId,
            PaymentStatus paymentStatus
    );

    List<Payment> findAllByBillPatientPatientIdOrderByCreatedAtDesc(
            Long patientId
    );

    List<Payment> findAllByPaymentStatusOrderByCreatedAtAsc(
            PaymentStatus paymentStatus
    );

    @Query("""
            SELECT p
            FROM Payment p
            JOIN FETCH p.bill b
            JOIN FETCH b.patient pt
            WHERE (:billId = 0 OR b.billId = :billId)
              AND (:patientId = 0 OR pt.patientId = :patientId)
              AND (:reference = '' OR LOWER(COALESCE(p.paymentReference, '')) LIKE LOWER(CONCAT('%', :reference, '%'))
                   OR LOWER(COALESCE(p.receiptNumber, '')) LIKE LOWER(CONCAT('%', :reference, '%')))
              AND p.createdAt >= :fromDate
              AND p.createdAt < :toDate
            ORDER BY p.createdAt DESC, p.paymentId DESC
            """)
    List<Payment> searchForReceptionist(
            @Param("billId") long billId,
            @Param("patientId") long patientId,
            @Param("reference") String reference,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate
    );
}
