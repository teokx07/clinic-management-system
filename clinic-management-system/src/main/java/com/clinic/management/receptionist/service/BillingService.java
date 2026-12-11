package com.clinic.management.receptionist.service;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.entity.BillItem;
import com.clinic.management.billing.repository.BillItemRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.common.enums.PaymentMethod;
import com.clinic.management.common.enums.PaymentStatus;
import com.clinic.management.notification.event.PaymentSuccessfulEvent;
import com.clinic.management.payment.entity.Payment;
import com.clinic.management.payment.repository.PaymentRepository;
import com.clinic.management.receptionist.workspace.dto.BillItemForm;
import com.clinic.management.receptionist.dto.BillingViews.BillDetail;
import com.clinic.management.receptionist.dto.BillingViews.BillSummary;
import com.clinic.management.receptionist.dto.BillingViews.PaymentView;
import com.clinic.management.receptionist.dto.BillingViews.Receipt;
import com.clinic.management.receptionist.dto.PaymentForm;
import com.clinic.management.receptionist.entity.RcptBillDetails;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.RcptBillDetailsRepository;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.BillForm;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class BillingService {

    private static final LocalDateTime EARLIEST = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime LATEST = LocalDateTime.of(2100, 1, 1, 0, 0);

    private final BillRepository billRepository;
    private final BillItemRepository billItemRepository;
    private final PaymentRepository paymentRepository;
    private final RcptBillDetailsRepository detailsRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReceptionistRepository receptionistRepository;
    private final OrderedTestRepository orderedTestRepository;
    private final ApplicationEventPublisher eventPublisher;

    @org.springframework.beans.factory.annotation.Autowired
    private com.clinic.management.receptionist.workspace.security.BranchScope scope;

    public BillingService(BillRepository billRepository,
                          BillItemRepository billItemRepository,
                          PaymentRepository paymentRepository,
                          RcptBillDetailsRepository detailsRepository,
                          AppointmentRepository appointmentRepository,
                          ReceptionistRepository receptionistRepository,
                          OrderedTestRepository orderedTestRepository,
                          ApplicationEventPublisher eventPublisher) {
        this.billRepository = billRepository;
        this.billItemRepository = billItemRepository;
        this.paymentRepository = paymentRepository;
        this.detailsRepository = detailsRepository;
        this.appointmentRepository = appointmentRepository;
        this.receptionistRepository = receptionistRepository;
        this.orderedTestRepository = orderedTestRepository;
        this.eventPublisher = eventPublisher;
    }

    public static List<PaymentMethod> counterMethods() {
        return List.of(PaymentMethod.CASH, PaymentMethod.CARD);
    }

    @Transactional
    public Bill createBill(BillForm form, Long userAccountId) {
        Receptionist receptionist = requireReceptionist(userAccountId);

        Appointment appointment = appointmentRepository
                .findByAppointmentIdForUpdate(form.getAppointmentId())
                .orElseThrow(() -> new BusinessRuleException("appointmentId",
                        "No appointment was found with this ID."));

        if (!appointment.getPatient().getPatientId().equals(form.getPatientId())) {
            throw new BusinessRuleException("patientId",
                    "This patient does not match the patient of the selected appointment.");
        }
        if (!appointment.getBranch().getBranchId().equals(receptionist.getBranch().getBranchId())) {
            throw new BusinessRuleException("appointmentId",
                    "You cannot create bills for another branch.");
        }
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new BusinessRuleException("appointmentId",
                    "A bill can only be created after the consultation is completed.");
        }
        if (billRepository.existsByAppointmentAppointmentId(appointment.getAppointmentId())) {
            throw new BusinessRuleException("appointmentId",
                    "A bill already exists for this appointment.");
        }

        Bill bill = new Bill(
                appointment,
                appointment.getPatient(),
                appointment.getBranch(),
                generateBillNumber(),
                BigDecimal.ZERO,
                receptionist
        );
        bill = billRepository.saveAndFlush(bill);

        applyItemsAndTotals(bill, form, true);
        return billRepository.saveAndFlush(bill);
    }

    @Transactional(readOnly = true)
    public List<BillSummary> searchBills(Long billId, Long patientId, Long appointmentId,
                                         String status, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The 'from' date must not be after the 'to' date.");
        }
        BillStatus parsed = parseBillStatus(status);
        List<Bill> bills = billRepository.searchForReceptionist(
                billId == null ? 0L : billId,
                patientId == null ? 0L : patientId,
                appointmentId == null ? 0L : appointmentId,
                parsed == null,
                parsed == null ? BillStatus.UNPAID : parsed,
                startOf(from), endOf(to));

        List<BillSummary> result = new ArrayList<>();
        for (Bill bill : bills) {
            if (!scope.allows(bill.getBranch().getBranchId())) {
                continue;
            }
            BigDecimal paid = money(bill.getPaidAmount());
            BigDecimal balance = bill.getPaymentStatus() == BillStatus.CANCELLED
                    ? money(BigDecimal.ZERO)
                    : money(bill.getOutstandingBalance());
            result.add(new BillSummary(bill, bill.getPatient().getFullName(), paid, balance));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public BillDetail getDetail(Long billId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bill not found."));
        scope.require(bill.getBranch().getBranchId());
        return buildDetail(bill);
    }

    @Transactional
    public Bill updateBill(Long billId, BillForm form) {
        Bill bill = lockBill(billId);
        assertEditable(bill);
        applyItemsAndTotals(bill, form, false);
        return billRepository.saveAndFlush(bill);
    }

    @Transactional
    public Bill cancelBill(Long billId, String reason) {
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new BusinessRuleException("Please enter a cancellation reason.");
        }
        if (cleanReason.length() > 200) {
            throw new BusinessRuleException("The cancellation reason must not exceed 200 characters.");
        }
        Bill bill = lockBill(billId);
        if (bill.getPaymentStatus() == BillStatus.CANCELLED) {
            throw new BusinessRuleException("This bill is already cancelled.");
        }
        if (bill.getPaymentStatus() == BillStatus.PAID
                || paymentRepository.existsByBillBillIdAndPaymentStatus(billId, PaymentStatus.SUCCESS)) {
            throw new BusinessRuleException(
                    "A bill with a successful payment cannot be cancelled directly. "
                            + "Handle the payment through the clinic's refund or adjustment procedure first.");
        }

        bill.setPaymentStatus(BillStatus.CANCELLED);
        billRepository.saveAndFlush(bill);

        RcptBillDetails details = detailsRepository.findById(billId).orElseGet(() -> {
            RcptBillDetails d = new RcptBillDetails();
            d.setBillId(billId);
            d.setSubtotal(money(bill.getTotalAmount()));
            d.setDiscount(money(BigDecimal.ZERO));
            return d;
        });
        String existing = details.getNotes() == null || details.getNotes().isBlank() ? "" : details.getNotes() + "\n";
        details.setNotes(existing + "Cancelled: " + cleanReason);
        details.setCancelReason(cleanReason);
        details.setUpdatedAt(LocalDateTime.now());
        detailsRepository.save(details);
        return bill;
    }

    @Transactional
    public Payment recordPayment(Long billId, PaymentForm form, Long userAccountId) {
        if (!counterMethods().contains(form.getPaymentMethod())) {
            throw new BusinessRuleException("paymentMethod",
                    "Online payments are processed through the system and cannot be recorded at the counter. "
                            + "Choose Cash or Card.");
        }
        Receptionist receptionist = requireReceptionist(userAccountId);
        Bill bill = lockBill(billId);

        if (!bill.getBranch().getBranchId().equals(receptionist.getBranch().getBranchId())) {
            throw new BusinessRuleException("You cannot process payments for another branch.");
        }
        if (bill.getPaymentStatus() == BillStatus.CANCELLED) {
            throw new BusinessRuleException("This bill has been cancelled, so payments cannot be recorded.");
        }
        if (bill.getPaymentStatus() == BillStatus.PAID
                || bill.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("This bill is already fully paid.");
        }

        BigDecimal balance = money(bill.getOutstandingBalance());
        BigDecimal amount = money(form.getAmount());
        if (amount.compareTo(balance) != 0) {
            throw new BusinessRuleException("amount",
                    "Payment amount must equal the full outstanding balance (RM " + balance + ").");
        }

        Payment payment = new Payment(
                bill,
                bill.getBranch(),
                form.getPaymentMethod(),
                amount,
                receptionist
        );
        payment.setPaymentStatus(PaymentStatus.SUCCESS);

        String ref = blankToNull(form.getTransactionReference());
        payment.setPaymentReference(ref != null ? ref : generatePaymentReference());

        LocalDateTime paidAt = LocalDateTime.now();
        payment.setPaidAt(paidAt);
        payment.setReceiptNumber(generateReceiptNumber());

        bill.applyPayment(amount, paidAt);
        billRepository.saveAndFlush(bill);
        Payment saved = paymentRepository.saveAndFlush(payment);

        eventPublisher.publishEvent(new PaymentSuccessfulEvent(
                bill.getPatient().getEmail(),
                bill.getPatient().getFullName(),
                bill.getBillNumber(),
                bill.getBranch().getBranchName(),
                saved.getPaymentMethod().name(),
                saved.getAmount(),
                saved.getPaymentReference(),
                saved.getReceiptNumber(),
                saved.getPaidAt()
        ));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<PaymentView> searchPayments(Long billId, Long patientId, String reference,
                                            LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The 'from' date must not be after the 'to' date.");
        }
        String ref = reference == null ? "" : reference.trim();
        List<Payment> payments = paymentRepository.searchForReceptionist(
                billId == null ? 0L : billId,
                patientId == null ? 0L : patientId,
                ref, startOf(from), endOf(to));

        List<PaymentView> result = new ArrayList<>();
        for (Payment p : payments) {
            Bill b = p.getBill();
            if (!scope.allows(b.getBranch().getBranchId())) {
                continue;
            }
            result.add(new PaymentView(p, b.getBillId(), b.getBillNumber(),
                    b.getPatient().getPatientId(), b.getPatient().getFullName()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Receipt getReceipt(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found."));
        if (payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A receipt exists only for successful payments.");
        }
        scope.require(payment.getBill().getBranch().getBranchId());
        return new Receipt(payment, buildDetail(payment.getBill()));
    }

    /** Consultation fee of the logged-in receptionist's branch (shown pre-filled on the bill form). */
    @Transactional(readOnly = true)
    public BigDecimal consultationFee(Long userAccountId) {
        BigDecimal fee = requireReceptionist(userAccountId).getBranch().getConsultationFee();
        return fee == null ? null : money(fee);
    }

    private Receptionist requireReceptionist(Long userAccountId) {
        if (userAccountId == null) {
            throw new BusinessRuleException("Missing logged-in receptionist account.");
        }
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(userAccountId)
                .orElseThrow(() -> new BusinessRuleException("Receptionist profile not found."));
        if (!receptionist.isActive()) {
            throw new BusinessRuleException("Your receptionist profile is inactive.");
        }
        return receptionist;
    }

    private Bill lockBill(Long billId) {
        Bill bill = billRepository.findByBillIdForUpdate(billId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bill not found."));
        scope.require(bill.getBranch().getBranchId());
        return bill;
    }

    private void assertEditable(Bill bill) {
        if (bill.getPaymentStatus() != BillStatus.UNPAID) {
            throw new BusinessRuleException("Only unpaid bills can be edited.");
        }
        if (paymentRepository.existsByBillBillIdAndPaymentStatus(bill.getBillId(), PaymentStatus.SUCCESS)) {
            throw new BusinessRuleException(
                    "A payment has already been recorded for this bill, so it can no longer be edited.");
        }
    }

    private void applyItemsAndTotals(Bill bill, BillForm form, boolean creating) {
        List<BillItemForm> rows = form.getItems() == null ? List.of()
                : form.getItems().stream().filter(Objects::nonNull).toList();
        if (rows.isEmpty()) {
            throw new BusinessRuleException("Add at least one bill item.");
        }

        for (BillItemForm row : rows) {
            if (row.getItemType() != com.clinic.management.common.enums.BillItemType.CONSULTATION) {
                throw new BusinessRuleException("Only CONSULTATION items can be added by hand. Medication items are "
                        + "added from Medication Dispensing and test items from the ordered clinical tests.");
            }
        }

        if (!creating) {
            List<BillItem> existing = billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(bill.getBillId());
            if (!existing.isEmpty()) {
                billItemRepository.deleteAll(existing);
                billItemRepository.flush();
            }
        }

        List<BillItem> newItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (BillItemForm row : rows) {
            // The consultation fee is set per branch (Branches page), so it is not typed in by hand.
            BigDecimal unitPrice = row.getItemType() == com.clinic.management.common.enums.BillItemType.CONSULTATION
                    && bill.getBranch().getConsultationFee() != null
                    ? money(bill.getBranch().getConsultationFee())
                    : money(row.getUnitPrice());
            BigDecimal lineSubtotal = unitPrice.multiply(BigDecimal.valueOf(row.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            OrderedTest orderedTest = null;
            if (row.getOrderedTestId() != null) {
                orderedTest = orderedTestRepository.findById(row.getOrderedTestId()).orElse(null);
            }

            newItems.add(new BillItem(
                    bill,
                    row.getDescription().trim(),
                    row.getItemType(),
                    row.getQuantity(),
                    unitPrice,
                    lineSubtotal,
                    orderedTest,
                    null
            ));
            subtotal = subtotal.add(lineSubtotal);
        }

        BigDecimal discount = money(form.getDiscount());
        if (discount.compareTo(subtotal) >= 0) {
            throw new BusinessRuleException("discount",
                    "The discount must be less than the subtotal (RM " + subtotal + ").");
        }

        billItemRepository.saveAllAndFlush(newItems);
        bill.setTotalAmount(subtotal.subtract(discount));

        RcptBillDetails details = detailsRepository.findById(bill.getBillId()).orElseGet(() -> {
            RcptBillDetails d = new RcptBillDetails();
            d.setBillId(bill.getBillId());
            return d;
        });
        if (creating) {
            details.setMedicalRecordId(form.getMedicalRecordId());
        }
        details.setSubtotal(subtotal);
        details.setDiscount(discount);
        details.setNotes(blankToNull(form.getNotes()));
        details.setUpdatedAt(LocalDateTime.now());
        detailsRepository.save(details);
    }

    private BillDetail buildDetail(Bill bill) {
        List<BillItem> items = billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(bill.getBillId());
        List<Payment> payments = paymentRepository.findAllByBillBillIdOrderByCreatedAtDesc(bill.getBillId());
        RcptBillDetails details = detailsRepository.findById(bill.getBillId()).orElseGet(() -> {
            RcptBillDetails fallback = new RcptBillDetails();
            fallback.setBillId(bill.getBillId());
            BigDecimal itemsSum = items.stream()
                    .map(BillItem::getSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            fallback.setSubtotal(itemsSum.compareTo(BigDecimal.ZERO) > 0 ? itemsSum : money(bill.getTotalAmount()));
            fallback.setDiscount(fallback.getSubtotal().subtract(money(bill.getTotalAmount())).max(BigDecimal.ZERO));
            return fallback;
        });

        BigDecimal paid = money(bill.getPaidAmount());
        BigDecimal balance = bill.getPaymentStatus() == BillStatus.CANCELLED
                ? money(BigDecimal.ZERO)
                : money(bill.getOutstandingBalance());
        boolean editable = bill.getPaymentStatus() == BillStatus.UNPAID && paid.signum() == 0;
        return new BillDetail(bill, details, bill.getPatient().getFullName(),
                items, payments, paid, balance, editable);
    }

    private static String generateBillNumber() {
        return "BILL-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }

    private static String generatePaymentReference() {
        return "PAY-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }

    private static String generateReceiptNumber() {
        return "RCP-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }

    private static BillStatus parseBillStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return null;
        }
        try {
            return BillStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static LocalDateTime startOf(LocalDate date) {
        return date == null ? EARLIEST : date.atStartOfDay();
    }

    private static LocalDateTime endOf(LocalDate date) {
        return date == null ? LATEST : date.plusDays(1).atStartOfDay();
    }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
