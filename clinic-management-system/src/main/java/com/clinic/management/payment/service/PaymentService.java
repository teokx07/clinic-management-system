
package com.clinic.management.payment.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.common.enums.PaymentMethod;
import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.payment.dto.CreatePaymentRequest;
import com.clinic.management.payment.dto.PaymentResponse;
import com.clinic.management.payment.entity.Payment;
import com.clinic.management.payment.repository.PaymentRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PaymentService {

    private static final int ONLINE_PAYMENT_SUCCESS_RATE = 90;

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final ReceptionistRepository receptionistRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            BillRepository billRepository,
            ReceptionistRepository receptionistRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.billRepository = billRepository;
        this.receptionistRepository = receptionistRepository;
    }

    @Transactional
    public PaymentResponse processPayment(
            CreatePaymentRequest request,
            UserAccount actor
    ) {
        if (request == null
                || request.getBillId() == null
                || request.getPaymentMethod() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bill ID and payment method are required."
            );
        }

        Receptionist receptionist = getActiveReceptionist(actor);

        Branch branch = receptionist.getBranch();

        if (!branch.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your assigned branch is inactive."
            );
        }

        Bill bill = billRepository.findByBillIdForUpdate(
                request.getBillId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Bill not found."
        ));

        if (!bill.getBranch().getBranchId()
                .equals(branch.getBranchId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot process payments for another branch."
            );
        }

        if (bill.getPaymentStatus() == BillStatus.PAID) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This bill has already been paid."
            );
        }

        if (paymentRepository.existsByBillBillIdAndPaymentStatus(
                bill.getBillId(),
                PaymentStatus.SUCCESS
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A successful payment already exists for this bill."
            );
        }

        Payment payment = new Payment(
                bill,
                bill.getBranch(),
                request.getPaymentMethod(),
                bill.getTotalAmount(),
                receptionist
        );

        payment.setPaymentReference(generatePaymentReference());

        PaymentStatus result = determinePaymentResult(
                request.getPaymentMethod()
        );

        payment.setPaymentStatus(result);

        if (result == PaymentStatus.SUCCESS) {
            LocalDateTime paidAt = LocalDateTime.now();

            payment.setPaidAt(paidAt);
            payment.setReceiptNumber(generateReceiptNumber());

            bill.setPaymentStatus(BillStatus.PAID);
            bill.setPaidAt(paidAt);

            billRepository.saveAndFlush(bill);
        }

        payment = paymentRepository.saveAndFlush(payment);

        return toPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByBillId(
            Long billId,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bill not found."
                ));

        validateBranchAccess(bill, receptionist);

        return paymentRepository
                .findAllByBillBillIdOrderByCreatedAtDesc(billId)
                .stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(
            Long paymentId,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found."
                ));

        validateBranchAccess(payment.getBill(), receptionist);

        return toPaymentResponse(payment);
    }

    private PaymentStatus determinePaymentResult(
            PaymentMethod paymentMethod
    ) {
        if (paymentMethod == PaymentMethod.CASH) {
            return PaymentStatus.SUCCESS;
        }

        boolean successful = ThreadLocalRandom.current()
                .nextInt(100) < ONLINE_PAYMENT_SUCCESS_RATE;

        return successful
                ? PaymentStatus.SUCCESS
                : PaymentStatus.FAILED;
    }

    private Receptionist getActiveReceptionist(UserAccount actor) {
        if (actor == null
                || actor.getRole() != UserRole.RECEPTIONIST
                || !actor.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active receptionist accounts can perform this action."
            );
        }

        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Receptionist profile not found."
                ));

        if (!receptionist.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your receptionist profile is inactive."
            );
        }

        return receptionist;
    }

    private void validateBranchAccess(
            Bill bill,
            Receptionist receptionist
    ) {
        if (!bill.getBranch().getBranchId()
                .equals(receptionist.getBranch().getBranchId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access payments belonging to another branch."
            );
        }
    }

    private String generatePaymentReference() {
        return "PAY-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase();
    }

    private String generateReceiptNumber() {
        return "RCP-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase();
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse();

        response.setPaymentId(payment.getPaymentId());
        response.setBillId(payment.getBill().getBillId());
        response.setBillNumber(payment.getBill().getBillNumber());

        response.setBranchId(payment.getBranch().getBranchId());
        response.setBranchName(payment.getBranch().getBranchName());

        response.setPaymentMethod(payment.getPaymentMethod());
        response.setPaymentStatus(payment.getPaymentStatus());
        response.setAmount(payment.getAmount());

        response.setPaymentReference(payment.getPaymentReference());
        response.setReceiptNumber(payment.getReceiptNumber());

        response.setProcessedByReceptionistName(
                payment.getProcessedByReceptionist().getFullName()
        );

        response.setPaidAt(payment.getPaidAt());
        response.setCreatedAt(payment.getCreatedAt());

        return response;
    }
}
