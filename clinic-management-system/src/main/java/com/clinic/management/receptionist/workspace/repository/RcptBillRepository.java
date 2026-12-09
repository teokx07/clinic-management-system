package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptBill;
import com.clinic.management.receptionist.workspace.entity.BillStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RcptBillRepository extends JpaRepository<RcptBill, Long> {

    /** Row lock so two receptionists cannot pay the same bill at the same moment. */
    @Query(value = "SELECT * FROM rcpt_bills WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<RcptBill> findByIdForUpdate(@Param("id") Long id);

    /** billId / patientId / appointmentId: 0 = any. When allStatuses is true the status parameter is ignored. */
    @Query("""
            select b from RcptBill b
            where (:billId = 0 or b.id = :billId)
              and (:patientId = 0 or b.patientId = :patientId)
              and (:appointmentId = 0 or b.appointmentId = :appointmentId)
              and (:allStatuses = true or b.status = :status)
              and b.billDate >= :fromDate and b.billDate < :toDate
            order by b.id desc
            """)
    List<RcptBill> search(@Param("billId") long billId,
                      @Param("patientId") long patientId,
                      @Param("appointmentId") long appointmentId,
                      @Param("allStatuses") boolean allStatuses,
                      @Param("status") BillStatus status,
                      @Param("fromDate") LocalDateTime fromDate,
                      @Param("toDate") LocalDateTime toDate);

    /** True when a PAID bill contains this clinical test (the result is then locked). */
    @Query("""
            select count(b) > 0 from RcptBill b join b.items i
            where i.medicalRecordTestId = :testId and b.status = com.clinic.management.receptionist.workspace.entity.BillStatus.PAID
            """)
    boolean existsPaidBillWithTest(@Param("testId") Long testId);
}
