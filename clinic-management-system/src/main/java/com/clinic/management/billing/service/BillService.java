
package com.clinic.management.billing.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.dto.BillItemResponse;
import com.clinic.management.billing.dto.BillResponse;
import com.clinic.management.billing.dto.CreateBillRequest;
import com.clinic.management.billing.entity.Bill;
import com.clinic.management.billing.entity.BillItem;
import com.clinic.management.billing.repository.BillItemRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.BillItemType;
import com.clinic.management.common.enums.DispensingStatus;
import com.clinic.management.common.enums.MedicationDecision;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.medicalrecord.repository.MedicalRecordRepository;
import com.clinic.management.medication.entity.Medication;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import com.clinic.management.prescription.entity.DispensingRecord;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.entity.PrescriptionItem;
import com.clinic.management.prescription.repository.DispensingRecordRepository;
import com.clinic.management.prescription.repository.PrescriptionItemRepository;
import com.clinic.management.prescription.repository.PrescriptionRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class BillService {

    private final BillRepository billRepository;
    private final BillItemRepository billItemRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReceptionistRepository receptionistRepository;
    private final OrderedTestRepository orderedTestRepository;
    private final DispensingRecordRepository dispensingRecordRepository;
    private final PatientRepository patientRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;

    public BillService(
            BillRepository billRepository,
            BillItemRepository billItemRepository,
            AppointmentRepository appointmentRepository,
            ReceptionistRepository receptionistRepository,
            OrderedTestRepository orderedTestRepository,
            DispensingRecordRepository dispensingRecordRepository,
            PatientRepository patientRepository,
            MedicalRecordRepository medicalRecordRepository,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository
    ) {
        this.billRepository = billRepository;
        this.billItemRepository = billItemRepository;
        this.appointmentRepository = appointmentRepository;
        this.receptionistRepository = receptionistRepository;
        this.orderedTestRepository = orderedTestRepository;
        this.dispensingRecordRepository = dispensingRecordRepository;
        this.patientRepository = patientRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
    }

    @Transactional(readOnly = true)
    public List<BillResponse> getMyBills(UserAccount actor) {
        if (actor == null || !actor.isActive() || actor.getRole() != UserRole.PATIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active Patient account is required."
            );
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Patient::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active Patient profile not found."
                ));

        return billRepository
                .findAllByPatientPatientIdOrderByCreatedAtDesc(patient.getPatientId())
                .stream()
                .map(bill -> toBillResponse(
                        bill,
                        billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(
                                bill.getBillId()
                        )
                ))
                .toList();
    }

    @Transactional
    public BillResponse createBill(
            CreateBillRequest request,
            UserAccount actor
    ) {
        if (request == null || request.getAppointmentId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment ID is required."
            );
        }

        Receptionist receptionist = getActiveReceptionist(actor);

        Appointment appointment = appointmentRepository
                .findByAppointmentIdForUpdate(request.getAppointmentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found."
                ));

        Branch branch = receptionist.getBranch();

        if (!branch.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your assigned branch is inactive."
            );
        }

        if (!appointment.getBranch().getBranchId()
                .equals(branch.getBranchId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot generate bills for another branch."
            );
        }

        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A bill can only be generated for a completed appointment."
            );
        }

        if (billRepository.existsByAppointmentAppointmentId(
                appointment.getAppointmentId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A bill already exists for this appointment."
            );
        }

        MedicalRecord medicalRecord = medicalRecordRepository
                .findCurrentRecordByAppointmentId(
                        appointment.getAppointmentId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A current medical record is required before billing."
                ));

        if (medicalRecord.getMedicationDecision()
                == MedicationDecision.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The doctor must resolve the medication decision before billing."
            );
        }

        if (medicalRecord.getMedicationDecision()
                == MedicationDecision.PRESCRIBED) {

            Prescription prescription = prescriptionRepository
                    .findByAppointmentAppointmentIdAndCurrentTrue(
                            appointment.getAppointmentId()
                    )
                    .filter(p -> p.getPrescriptionStatus()
                            == PrescriptionStatus.ACTIVE)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "The active prescription could not be found."
                    ));

            List<PrescriptionItem> prescriptionItems =
                    prescriptionItemRepository
                            .findAllByPrescriptionPrescriptionId(
                                    prescription.getPrescriptionId()
                            );

            if (prescriptionItems.isEmpty()
                    || prescriptionItems.stream().anyMatch(item ->
                    item.getDispensingStatus()
                            != DispensingStatus.FULLY_DISPENSED
            )) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "All prescribed medication must be fully dispensed before billing."
                );
            }
        }

        Patient patient = appointment.getPatient();

        Bill bill = new Bill(
                appointment,
                patient,
                branch,
                generateBillNumber(),
                BigDecimal.ZERO,
                receptionist
        );

        bill = billRepository.saveAndFlush(bill);

        List<BillItem> billItems = new ArrayList<>();

        addConsultationItem(bill, branch, billItems);

        addClinicalTestItems(
                bill,
                appointment,
                branch,
                billItems
        );

        addMedicationItems(
                bill,
                appointment,
                branch,
                billItems
        );

        if (billItems.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot generate a bill without billable items."
            );
        }

        billItemRepository.saveAllAndFlush(billItems);

        BigDecimal totalAmount = billItems.stream()
                .map(BillItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        bill.setTotalAmount(totalAmount);

        bill = billRepository.saveAndFlush(bill);

        List<BillItem> savedItems =
                billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(
                        bill.getBillId()
                );

        return toBillResponse(bill, savedItems);
    }

    @Transactional(readOnly = true)
    public List<BillResponse> getBranchBills(UserAccount actor) {
        Receptionist receptionist = getActiveReceptionist(actor);
        return billRepository
                .findAllByBranchBranchIdOrderByCreatedAtDesc(
                        receptionist.getBranch().getBranchId()
                )
                .stream()
                .map(bill -> toBillResponse(
                        bill,
                        billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(
                                bill.getBillId()
                        )
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public BillResponse getBillById(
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

        List<BillItem> items =
                billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(
                        bill.getBillId()
                );

        return toBillResponse(bill, items);
    }

    @Transactional(readOnly = true)
    public BillResponse getBillByAppointmentId(
            Long appointmentId,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        Bill bill = billRepository
                .findByAppointmentAppointmentId(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bill not found for this appointment."
                ));

        validateBranchAccess(bill, receptionist);

        List<BillItem> items =
                billItemRepository.findAllByBillBillIdOrderByCreatedAtAsc(
                        bill.getBillId()
                );

        return toBillResponse(bill, items);
    }

    private void addConsultationItem(
            Bill bill,
            Branch branch,
            List<BillItem> billItems
    ) {
        BigDecimal consultationFee = branch.getConsultationFee();

        validatePrice(consultationFee, "Consultation fee");

        billItems.add(new BillItem(
                bill,
                "Consultation fee",
                BillItemType.CONSULTATION,
                1,
                consultationFee,
                consultationFee,
                null,
                null
        ));
    }

    private void addClinicalTestItems(
            Bill bill,
            Appointment appointment,
            Branch branch,
            List<BillItem> billItems
    ) {
        List<OrderedTest> orderedTests =
                orderedTestRepository
                        .findAllByAppointmentAppointmentIdOrderByCreatedAtAsc(
                                appointment.getAppointmentId()
                        );

        for (OrderedTest orderedTest : orderedTests) {

            if (!orderedTest.getBranch().getBranchId()
                    .equals(branch.getBranchId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An ordered test belongs to another branch."
                );
            }

            if (billItemRepository.existsByOrderedTestOrderedTestId(
                    orderedTest.getOrderedTestId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An ordered test has already been billed."
                );
            }

            String testName =
                    orderedTest.getClinicalTestType().getTestName();

            BigDecimal unitPrice =
                    orderedTest.getClinicalTestType().getStandardPrice();

            validatePrice(unitPrice, "Clinical test price");

            billItems.add(new BillItem(
                    bill,
                    "Clinical test: " + testName,
                    BillItemType.TEST,
                    1,
                    unitPrice,
                    unitPrice,
                    orderedTest,
                    null
            ));
        }
    }

    private void addMedicationItems(
            Bill bill,
            Appointment appointment,
            Branch branch,
            List<BillItem> billItems
    ) {
        List<DispensingRecord> dispensingRecords =
                dispensingRecordRepository.findAllByAppointmentId(
                        appointment.getAppointmentId()
                );

        for (DispensingRecord record : dispensingRecords) {

            if (!record.getBranch().getBranchId()
                    .equals(branch.getBranchId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A dispensing record belongs to another branch."
                );
            }

            if (billItemRepository
                    .existsByDispensingRecordDispensingRecordId(
                            record.getDispensingRecordId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A dispensing record has already been billed."
                );
            }

            int quantity = record.getQuantityDispensed();

            if (quantity <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A dispensing record has an invalid quantity."
                );
            }

            Medication medication =
                    record.getPrescriptionItem().getMedication();

            BigDecimal unitPrice = medication.getStandardPrice();

            validatePrice(unitPrice, "Medication price");

            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            String description = "Medication: "
                    + medication.getMedicationName();

            billItems.add(new BillItem(
                    bill,
                    description,
                    BillItemType.MEDICATION,
                    quantity,
                    unitPrice,
                    subtotal,
                    null,
                    record
            ));
        }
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
                    "You cannot access bills belonging to another branch."
            );
        }
    }

    private void validatePrice(
            BigDecimal price,
            String description
    ) {
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    description + " is invalid."
            );
        }
    }

    private String generateBillNumber() {
        return "BILL-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase();
    }

    private BillResponse toBillResponse(
            Bill bill,
            List<BillItem> items
    ) {
        BillResponse response = new BillResponse();

        response.setBillId(bill.getBillId());
        response.setAppointmentId(
                bill.getAppointment().getAppointmentId()
        );

        response.setPatientId(
                bill.getPatient().getPatientId()
        );
        response.setPatientName(
                bill.getPatient().getFullName()
        );
        response.setPatientEmail(
                bill.getPatient().getEmail()
        );
        response.setPatientPhone(
                bill.getPatient().getPhone()
        );

        response.setBranchId(
                bill.getBranch().getBranchId()
        );
        response.setBranchName(
                bill.getBranch().getBranchName()
        );

        response.setBillNumber(bill.getBillNumber());
        response.setTotalAmount(bill.getTotalAmount());
        response.setPaidAmount(bill.getPaidAmount());
        response.setOutstandingBalance(bill.getOutstandingBalance());
        response.setPaymentStatus(bill.getPaymentStatus());

        response.setCreatedByReceptionistName(
                bill.getCreatedByReceptionist().getFullName()
        );

        response.setCreatedAt(bill.getCreatedAt());
        response.setPaidAt(bill.getPaidAt());

        response.setItems(
                items.stream()
                        .map(this::toBillItemResponse)
                        .toList()
        );

        return response;
    }

    private BillItemResponse toBillItemResponse(BillItem item) {
        BillItemResponse response = new BillItemResponse();

        response.setBillItemId(item.getBillItemId());
        response.setDescription(item.getDescription());
        response.setItemType(item.getItemType());
        response.setQuantity(item.getQuantity());
        response.setUnitPrice(item.getUnitPrice());
        response.setSubtotal(item.getSubtotal());
        response.setCreatedAt(item.getCreatedAt());

        return response;
    }
}
