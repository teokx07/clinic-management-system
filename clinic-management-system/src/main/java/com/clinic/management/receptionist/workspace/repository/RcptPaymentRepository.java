package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptPayment;
import com.clinic.management.receptionist.workspace.entity.PaymentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RcptPaymentRepository extends JpaRepository<RcptPayment, Long> {

    List<RcptPayment> findByBillIdOrderByIdAsc(Long billId);

    boolean existsByBillIdAndStatus(Long billId, PaymentStatus status);

    /** Returns null when there are no matching payments. */
    @Query("select sum(p.amount) from RcptPayment p where p.bill.id = :billId and p.status = :status")
    BigDecimal sumByBillAndStatus(@Param("billId") Long billId, @Param("status") PaymentStatus status);

    /** Rows of [billId, sum(amount)] for the given bills. */
    @Query("""
            select p.bill.id, sum(p.amount) from RcptPayment p
            where p.bill.id in :billIds and p.status = :status
            group by p.bill.id
            """)
    List<Object[]> sumByBillsAndStatus(@Param("billIds") Collection<Long> billIds,
                                       @Param("status") PaymentStatus status);

    /** billId / patientId: 0 = any. reference: '' = any. */
    @Query("""
            select p from RcptPayment p
            where (:billId = 0 or p.bill.id = :billId)
              and (:patientId = 0 or p.bill.patientId = :patientId)
              and (:reference = '' or lower(p.transactionReference) like lower(concat('%', :reference, '%')))
              and p.paymentDate >= :fromDate and p.paymentDate < :toDate
            order by p.id desc
            """)
    List<RcptPayment> search(@Param("billId") long billId,
                         @Param("patientId") long patientId,
                         @Param("reference") String reference,
                         @Param("fromDate") LocalDateTime fromDate,
                         @Param("toDate") LocalDateTime toDate);
}
