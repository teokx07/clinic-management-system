package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.dto.BillForm;
import com.clinic.management.receptionist.workspace.dto.BillItemForm;
import com.clinic.management.receptionist.workspace.dto.PaymentForm;
import com.clinic.management.receptionist.workspace.entity.RcptBill;
import com.clinic.management.receptionist.workspace.entity.RcptBillItem;
import com.clinic.management.receptionist.workspace.entity.BillStatus;
import com.clinic.management.receptionist.workspace.entity.RcptPayment;
import com.clinic.management.receptionist.workspace.entity.PaymentStatus;
import com.clinic.management.receptionist.workspace.repository.RcptBillRepository;
import com.clinic.management.receptionist.workspace.repository.RcptPaymentRepository;

import com.clinic.management.receptionist.workspace.dto.BillingViews.BillDetail;
import com.clinic.management.receptionist.workspace.dto.BillingViews.BillSummary;
import com.clinic.management.receptionist.workspace.dto.BillingViews.PaymentView;
import com.clinic.management.receptionist.workspace.dto.BillingViews.Receipt;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.entity.PaymentMethod;
import com.clinic.management.receptionist.workspace.integration.ConsultationGateway;
import com.clinic.management.receptionist.workspace.integration.ConsultationInfo;
import com.clinic.management.receptionist.workspace.integration.PatientDirectory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class BillingService {

    private static final LocalDateTime EARLIEST = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime LATEST = LocalDateTime.of(2100, 1, 1, 0, 0);
    private static final DateTimeFormatter REF_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final RcptBillRepository billRepository;
    private final RcptPaymentRepository paymentRepository;
    private final PatientDirectory patientDirectory;
    private final ConsultationGateway consultationGateway;
    private final SecureRandom random = new SecureRandom();

    public BillingService(RcptBillRepository billRepository,
                          RcptPaymentRepository paymentRepository,
                          PatientDirectory patientDirectory,
                          ConsultationGateway consultationGateway) {
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
        this.patientDirectory = patientDirectory;
        this.consultationGateway = consultationGateway;
    }

    // =====================================================================
    // Bills: create / view & search / update / cancel
    // =====================================================================

    /**
     * Creates a bill. Bills are only generated after a consultation: the appointment must exist, its
     * consultation must be completed and it must belong to the same patient.
     *
     * @param staffId id of the logged-in receptionist (stored in bills.created_by_receptionist_id), may be null
     */
    @Transactional
    public RcptBill createBill(BillForm form, Long staffId) {
        if (!patientDirectory.exists(form.getPatientId())) {
            throw new BusinessRuleException("patientId", "No patient was found with this ID.");
        }
        ConsultationInfo consultation = consultationGateway.findConsultation(form.getAppointmentId())
                .orElseThrow(() -> new BusinessRuleException("appointmentId",
                        "No appointment was found with this ID."));
        if (!consultation.completed()) {
            throw new BusinessRuleException("appointmentId",
                    "A bill can only be created after the consultation is completed.");
        }
        if (consultation.patientId() != null && !consultation.patientId().equals(form.getPatientId())) {
            throw new BusinessRuleException("patientId",
                    "This patient does not match the patient of the selected appointment.");
        }
        RcptBill bill = new RcptBill();
        bill.setPatientId(form.getPatientId());
        bill.setAppointmentId(form.getAppointmentId());
        bill.setMedicalRecordId(form.getMedicalRecordId());
        bill.setCreatedByReceptionistId(staffId);
        bill.setBillDate(LocalDateTime.now());
        bill.setStatus(BillStatus.UNPAID);
        applyItemsAndTotals(bill, form);
        return billRepository.save(bill);
    }

    @Transactional(readOnly = true)
    public List<BillSummary> searchBills(Long billId, Long patientId, Long appointmentId,
                                         String status, LocalDate from, LocalDate to) {
        LocalDateTime fromDate = startOf(from);
        LocalDateTime toDate = endOf(to);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The 'from' date must not be after the 'to' date.");
        }
        BillStatus parsed = parseBillStatus(status);
        List<RcptBill> bills = billRepository.search(
                billId == null ? 0L : billId,
                patientId == null ? 0L : patientId,
                appointmentId == null ? 0L : appointmentId,
                parsed == null,
                parsed == null ? BillStatus.UNPAID : parsed,
                fromDate, toDate);

        Map<Long, BigDecimal> paidByBill = new HashMap<>();
        if (!bills.isEmpty()) {
            List<Long> ids = bills.stream().map(RcptBill::getId).toList();
            for (Object[] row : paymentRepository.sumByBillsAndStatus(ids, PaymentStatus.SUCCESSFUL)) {
                paidByBill.put((Long) row[0], (BigDecimal) row[1]);
            }
        }
        List<BillSummary> result = new ArrayList<>();
        for (RcptBill bill : bills) {
            BigDecimal paid = money(paidByBill.get(bill.getId()));
            result.add(new BillSummary(bill, patientDirectory.displayName(bill.getPatientId()),
                    paid, balanceOf(bill, paid)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public BillDetail getDetail(Long billId) {
        RcptBill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bill not found."));
        return buildDetail(bill);
    }

    /** Only unpaid bills without any successful payment can be edited. Patient and links are fixed. */
    @Transactional
    public RcptBill updateBill(Long billId, BillForm form) {
        RcptBill bill = lockBill(billId);
        assertEditable(bill);
        applyItemsAndTotals(bill, form);
        return billRepository.save(bill);
    }

    /** "Delete" for bills is a cancellation: the record is kept for the audit trail. */
    @Transactional
    public RcptBill cancelBill(Long billId, String reason) {
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new BusinessRuleException("Please enter a cancellation reason.");
        }
        if (cleanReason.length() > 200) {
            throw new BusinessRuleException("The cancellation reason must not exceed 200 characters.");
        }
        RcptBill bill = lockBill(billId);
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new BusinessRuleException("This bill is already cancelled.");
        }
        if (bill.getStatus() == BillStatus.PAID
                || paymentRepository.existsByBillIdAndStatus(billId, PaymentStatus.SUCCESSFUL)) {
            throw new BusinessRuleException(
                    "A bill with a successful payment cannot be cancelled directly. "
                            + "Handle the payment through the clinic's refund or adjustment procedure first.");
        }
        bill.setStatus(BillStatus.CANCELLED);
        String existing = bill.getNotes() == null || bill.getNotes().isBlank() ? "" : bill.getNotes() + "\n";
        bill.setNotes(existing + "Cancelled: " + cleanReason);
        return billRepository.save(bill);
    }

    // =====================================================================
    // Payments: record / history / receipt
    // =====================================================================

    /**
     * COUNTER payment recorded by the receptionist (Cash or Card). Online methods are not accepted here:
     * online payments go through {@link #recordOnlinePayment}. Settles the bill automatically: when the
     * successful payments add up to the bill total the bill becomes PAID. The bill row is locked so
     * concurrent payments cannot overpay it. Card payments are simulated (no payment gateway).
     * Payments are never edited or deleted afterwards, so the billing history stays intact.
     *
     * @param staffId id of the logged-in receptionist (stored in payments.processed_by_receptionist_id), may be null
     */
    @Transactional
    public RcptPayment recordPayment(Long billId, PaymentForm form, Long staffId) {
        if (!form.getPaymentMethod().isCounter()) {
            throw new BusinessRuleException("paymentMethod",
                    "Online payments are processed through the system and cannot be recorded at the counter. "
                            + "Choose Cash or Card.");
        }
        RcptBill bill = lockBill(billId);
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new BusinessRuleException("This bill has been cancelled, so payments cannot be recorded.");
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new BusinessRuleException("This bill is already fully paid.");
        }

        BigDecimal paid = money(paymentRepository.sumByBillAndStatus(billId, PaymentStatus.SUCCESSFUL));
        BigDecimal balance = bill.getTotalAmount().subtract(paid);
        BigDecimal amount = money(form.getAmount());
        if (amount.compareTo(balance) > 0) {
            throw new BusinessRuleException("amount", "The amount (RM " + amount
                    + ") is more than the outstanding balance (RM " + balance + ").");
        }

        RcptPayment payment = new RcptPayment();
        payment.setBill(bill);
        payment.setProcessedByReceptionistId(staffId);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setAmount(amount);
        payment.setPaymentMethod(form.getPaymentMethod());
        payment.setStatus(PaymentStatus.SUCCESSFUL);
        payment.setNotes(blankToNull(form.getNotes()));

        String reference = blankToNull(form.getTransactionReference());
        if (reference == null && form.getPaymentMethod().isSimulated()) {
            reference = generateReference();
        }
        payment.setTransactionReference(reference);

        RcptPayment saved = paymentRepository.save(payment);

        if (paid.add(amount).compareTo(bill.getTotalAmount()) >= 0) {
            bill.setStatus(BillStatus.PAID);
            billRepository.save(bill);
        }
        return saved;
    }

    /**
     * SIMULATED ONLINE payment made by the patient through the system (no real payment gateway).
     * Pays the whole outstanding balance. processed_by_receptionist_id stays NULL because no receptionist is involved.
     * The caller (the patient-facing page) decides the simulated result: {@code simulatedSuccess = false}
     * stores a FAILED payment, which does not reduce the balance and leaves the bill UNPAID.
     *
     * @param patientId the logged-in patient; must be the patient the bill belongs to
     */
    @Transactional
    public RcptPayment recordOnlinePayment(Long billId, Long patientId, PaymentMethod method, boolean simulatedSuccess) {
        if (method == null || !method.isOnline()) {
            throw new BusinessRuleException("paymentMethod",
                    "Choose an online payment method (Card, Online transfer or E-wallet).");
        }
        RcptBill bill = lockBill(billId);
        if (patientId == null || !patientId.equals(bill.getPatientId())) {
            throw new BusinessRuleException("This bill does not belong to this patient.");
        }
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new BusinessRuleException("This bill has been cancelled, so it cannot be paid.");
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new BusinessRuleException("This bill is already fully paid.");
        }

        BigDecimal paid = money(paymentRepository.sumByBillAndStatus(billId, PaymentStatus.SUCCESSFUL));
        BigDecimal balance = bill.getTotalAmount().subtract(paid);

        RcptPayment payment = new RcptPayment();
        payment.setBill(bill);
        payment.setProcessedByReceptionistId(null);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setAmount(money(balance));
        payment.setPaymentMethod(method);
        payment.setTransactionReference(generateReference());
        payment.setStatus(simulatedSuccess ? PaymentStatus.SUCCESSFUL : PaymentStatus.FAILED);
        payment.setNotes(simulatedSuccess ? "Simulated online payment" : "Simulated online payment failed");
        RcptPayment saved = paymentRepository.save(payment);

        if (simulatedSuccess) {
            bill.setStatus(BillStatus.PAID);
            billRepository.save(bill);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<PaymentView> searchPayments(Long billId, Long patientId, String reference,
                                            LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The 'from' date must not be after the 'to' date.");
        }
        String ref = reference == null ? "" : reference.trim();
        List<RcptPayment> payments = paymentRepository.search(
                billId == null ? 0L : billId,
                patientId == null ? 0L : patientId,
                ref, startOf(from), endOf(to));
        List<PaymentView> result = new ArrayList<>();
        for (RcptPayment p : payments) {
            Long pid = p.getBill().getPatientId();
            result.add(new PaymentView(p, p.getBill().getId(), pid, patientDirectory.displayName(pid)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Receipt getReceipt(Long paymentId) {
        RcptPayment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found."));
        if (payment.getStatus() != PaymentStatus.SUCCESSFUL) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A receipt exists only for successful payments.");
        }
        return new Receipt(payment, buildDetail(payment.getBill()));
    }

    // =====================================================================
    // helpers
    // =====================================================================

    private RcptBill lockBill(Long billId) {
        return billRepository.findByIdForUpdate(billId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bill not found."));
    }

    private void assertEditable(RcptBill bill) {
        if (bill.getStatus() != BillStatus.UNPAID) {
            throw new BusinessRuleException("Only unpaid bills can be edited.");
        }
        if (paymentRepository.existsByBillIdAndStatus(bill.getId(), PaymentStatus.SUCCESSFUL)) {
            throw new BusinessRuleException(
                    "A payment has already been recorded for this bill, so it can no longer be edited.");
        }
    }

    private void applyItemsAndTotals(RcptBill bill, BillForm form) {
        List<BillItemForm> rows = form.getItems() == null ? List.of()
                : form.getItems().stream().filter(Objects::nonNull).toList();
        if (rows.isEmpty()) {
            throw new BusinessRuleException("Add at least one bill item.");
        }

        bill.getItems().clear();
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
        for (BillItemForm row : rows) {
            RcptBillItem item = new RcptBillItem();
            item.setDescription(row.getDescription().trim());
            item.setQuantity(row.getQuantity());
            item.setMedicalRecordTestId(row.getMedicalRecordTestId());
            item.setUnitPrice(money(row.getUnitPrice()));
            item.setAmount(money(row.getUnitPrice()).multiply(BigDecimal.valueOf(row.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP));
            bill.addItem(item);
            subtotal = subtotal.add(item.getAmount());
        }

        BigDecimal discount = money(form.getDiscount());
        if (discount.compareTo(subtotal) >= 0) {
            throw new BusinessRuleException("discount",
                    "The discount must be less than the subtotal (RM " + subtotal + ").");
        }
        bill.setSubtotal(subtotal);
        bill.setDiscount(discount);
        bill.setTotalAmount(subtotal.subtract(discount));
        bill.setNotes(blankToNull(form.getNotes()));
    }

    private BillDetail buildDetail(RcptBill bill) {
        List<RcptBillItem> items = new ArrayList<>(bill.getItems());
        List<RcptPayment> payments = paymentRepository.findByBillIdOrderByIdAsc(bill.getId());
        BigDecimal paid = money(paymentRepository.sumByBillAndStatus(bill.getId(), PaymentStatus.SUCCESSFUL));
        boolean editable = bill.getStatus() == BillStatus.UNPAID && paid.signum() == 0;
        return new BillDetail(bill, patientDirectory.displayName(bill.getPatientId()),
                items, payments, paid, balanceOf(bill, paid), editable);
    }

    private static BigDecimal balanceOf(RcptBill bill, BigDecimal paid) {
        if (bill.getStatus() == BillStatus.CANCELLED) {
            return money(null);
        }
        return bill.getTotalAmount().subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private String generateReference() {
        return "TXN" + LocalDateTime.now().format(REF_FORMAT) + String.format("%03d", random.nextInt(1000));
    }

    private static BillStatus parseBillStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return null;
        }
        try {
            return BillStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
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
