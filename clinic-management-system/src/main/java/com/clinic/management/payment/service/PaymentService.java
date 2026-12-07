package com.clinic.management.payment.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.PaymentMethod;
import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.notification.event.PaymentSuccessfulEvent;
import com.clinic.management.payment.dto.CreatePaymentRequest;
import com.clinic.management.payment.dto.PaymentResponse;
import com.clinic.management.payment.entity.Payment;
import com.clinic.management.payment.repository.PaymentRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final ReceptionistRepository receptionistRepository;
    private final PatientRepository patientRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentService(
            PaymentRepository paymentRepository,
            BillRepository billRepository,
            ReceptionistRepository receptionistRepository,
            PatientRepository patientRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.paymentRepository = paymentRepository;
        this.billRepository = billRepository;
        this.receptionistRepository = receptionistRepository;
        this.patientRepository = patientRepository;
        this.eventPublisher = eventPublisher;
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

        if (request.getPaymentMethod() != PaymentMethod.CASH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Receptionists can only process cash payments."
            );
        }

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

        if (bill.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This bill has already been paid."
            );
        }

        BigDecimal paymentAmount = resolvePaymentAmount(
                request.getAmount(),
                bill.getOutstandingBalance()
        );

        Payment payment = new Payment(
                bill,
                bill.getBranch(),
                request.getPaymentMethod(),
                paymentAmount,
                receptionist
        );

        payment.setPaymentReference(generatePaymentReference());
        payment.setPaymentStatus(PaymentStatus.SUCCESS);

        LocalDateTime paidAt = LocalDateTime.now();

        payment.setPaidAt(paidAt);
        payment.setReceiptNumber(generateReceiptNumber());

        bill.applyPayment(paymentAmount, paidAt);
        billRepository.saveAndFlush(bill);

        payment = paymentRepository.saveAndFlush(payment);

        publishPaymentSuccessfulEvent(payment);

        return toPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public Bill getBillForPatient(Long billId, UserAccount actor) {
        Patient patient = getActivePatient(actor);

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bill not found."
                ));

        if (!bill.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another patient's bill."
            );
        }

        return bill;
    }

    @Transactional
    public PaymentResponse submitPatientPayment(
            Long billId,
            CreatePaymentRequest request,
            PaymentStatus simulatedResult,
            UserAccount actor
    ) {
        Patient patient = getActivePatient(actor);

        if (request == null
                || request.getPaymentMethod() == null
                || request.getPaymentMethod() == PaymentMethod.CASH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select BANK, E_WALLET or CARD for an online payment."
            );
        }

        if (simulatedResult != PaymentStatus.SUCCESS
                && simulatedResult != PaymentStatus.FAILED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a valid simulated payment result."
            );
        }

        Bill bill = billRepository.findByBillIdForUpdate(billId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bill not found."
                ));

        if (!bill.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot pay another patient's bill."
            );
        }

        if (bill.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This bill has already been paid."
            );
        }

        BigDecimal paymentAmount = resolvePaymentAmount(
                request.getAmount(),
                bill.getOutstandingBalance()
        );

        Payment payment = new Payment(
                bill,
                bill.getBranch(),
                request.getPaymentMethod(),
                paymentAmount,
                null
        );

        payment.setPaymentReference(generatePaymentReference());
        payment.setPaymentStatus(PaymentStatus.PENDING);

        payment = paymentRepository.saveAndFlush(payment);

        payment.setPaymentStatus(simulatedResult);

        if (simulatedResult == PaymentStatus.SUCCESS) {
            LocalDateTime paidAt = LocalDateTime.now();

            payment.setPaidAt(paidAt);
            payment.setReceiptNumber(generateReceiptNumber());

            bill.applyPayment(paymentAmount, paidAt);
            billRepository.saveAndFlush(bill);
        }

        payment = paymentRepository.saveAndFlush(payment);

        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            publishPaymentSuccessfulEvent(payment);
        }

        return toPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getSuccessfulPaymentForPatient(
            Long paymentId,
            UserAccount actor
    ) {
        Patient patient = getActivePatient(actor);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found."
                ));

        if (!payment.getBill().getPatient().getPatientId().equals(patient.getPatientId())
                || payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Successful payment not found."
            );
        }

        return toPaymentResponse(payment);
    }

    private Patient getActivePatient(UserAccount actor) {
        if (actor == null
                || !actor.isActive()
                || actor.getRole() != UserRole.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active Patient account is required."
            );
        }

        return patientRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Patient::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active Patient profile not found."
                ));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments(UserAccount actor) {
        Patient patient = getActivePatient(actor);

        return paymentRepository
                .findAllByBillPatientPatientIdOrderByCreatedAtDesc(
                        patient.getPatientId()
                )
                .stream()
                .map(this::toPaymentResponse)
                .toList();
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

    private BigDecimal resolvePaymentAmount(
            BigDecimal requestedAmount,
            BigDecimal outstandingBalance
    ) {
        BigDecimal amount = requestedAmount == null
                ? outstandingBalance
                : requestedAmount;

        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount can have no more than two decimal places."
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.compareTo(outstandingBalance) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount must be greater than zero and cannot exceed the outstanding balance."
            );
        }

        return amount;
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
                payment.getProcessedByReceptionist() == null
                        ? null
                        : payment.getProcessedByReceptionist().getFullName()
        );

        response.setPaidAt(payment.getPaidAt());
        response.setCreatedAt(payment.getCreatedAt());

        return response;
    }

    private void publishPaymentSuccessfulEvent(Payment payment) {
        Bill bill = payment.getBill();
        Patient patient = bill.getPatient();

        eventPublisher.publishEvent(
                new PaymentSuccessfulEvent(
                        patient.getEmail(),
                        patient.getFullName(),
                        bill.getBillNumber(),
                        bill.getBranch().getBranchName(),
                        payment.getPaymentMethod().name(),
                        payment.getAmount(),
                        payment.getPaymentReference(),
                        payment.getReceiptNumber(),
                        payment.getPaidAt()
                )
        );
    }
}