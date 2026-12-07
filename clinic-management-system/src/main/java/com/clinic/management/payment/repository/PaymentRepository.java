
package com.clinic.management.payment.repository;

import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
}
