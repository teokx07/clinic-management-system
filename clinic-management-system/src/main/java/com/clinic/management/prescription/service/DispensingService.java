
package com.clinic.management.prescription.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.DispensingStatus;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medication.dto.DispenseMedicationRequest;
import com.clinic.management.medication.entity.MedicationInventory;
import com.clinic.management.medication.repository.MedicationInventoryRepository;
import com.clinic.management.prescription.dto.DispensingRecordResponse;
import com.clinic.management.prescription.entity.DispensingRecord;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.entity.PrescriptionItem;
import com.clinic.management.prescription.repository.DispensingRecordRepository;
import com.clinic.management.prescription.repository.PrescriptionItemRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class DispensingService {

    private final DispensingRecordRepository dispensingRecordRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final MedicationInventoryRepository medicationInventoryRepository;
    private final ReceptionistRepository receptionistRepository;

    public DispensingService(
            DispensingRecordRepository dispensingRecordRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            MedicationInventoryRepository medicationInventoryRepository,
            ReceptionistRepository receptionistRepository
    ) {
        this.dispensingRecordRepository = dispensingRecordRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.medicationInventoryRepository = medicationInventoryRepository;
        this.receptionistRepository = receptionistRepository;
    }

    public List<DispensingRecordResponse> dispenseMedication(
            DispenseMedicationRequest request,
            UserAccount actor
    ) {
        if (request == null
                || request.getPrescriptionItemId() == null
                || request.getQuantityDispensed() <= 0) {
            throw new IllegalArgumentException(
                    "A valid prescription item and dispensing quantity are required"
            );
        }

        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException(
                    "Receptionist branch is unavailable"
            );
        }

        PrescriptionItem prescriptionItem =
                prescriptionItemRepository.findByIdForUpdate(
                        request.getPrescriptionItemId()
                ).orElseThrow(() -> new IllegalArgumentException(
                        "Prescription item not found"
                ));

        Prescription prescription = prescriptionItem.getPrescription();

        if (!prescription.isCurrent()
                || prescription.getPrescriptionStatus()
                != PrescriptionStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only current active prescriptions can be dispensed"
            );
        }

        if (prescription.getAppointment() == null
                || prescription.getAppointment().getBranch() == null
                || !prescription.getAppointment().getBranch()
                .getBranchId().equals(branch.getBranchId())) {
            throw new IllegalStateException(
                    "Prescription does not belong to your branch"
            );
        }

        if (prescriptionItem.getMedication() == null
                || !prescriptionItem.getMedication().isActive()) {
            throw new IllegalStateException(
                    "Prescribed medication is inactive"
            );
        }

        long alreadyDispensed =
                dispensingRecordRepository.getTotalQuantityDispensed(
                        prescriptionItem.getPrescriptionItemId()
                );

        int prescribedQuantity = prescriptionItem.getPrescribedQuantity();
        int requestedQuantity = request.getQuantityDispensed();

        if (alreadyDispensed + requestedQuantity > prescribedQuantity) {
            throw new IllegalArgumentException(
                    "Dispensing quantity exceeds the remaining prescribed quantity"
            );
        }

        List<MedicationInventory> eligibleBatches =
                medicationInventoryRepository.findEligibleBatchesForUpdate(
                        branch.getBranchId(),
                        prescriptionItem.getMedication().getMedicationId(),
                        LocalDate.now()
                );

        long totalAvailable = eligibleBatches.stream()
                .mapToLong(MedicationInventory::getQuantityAvailable)
                .sum();

        if (totalAvailable < requestedQuantity) {
            throw new IllegalStateException(
                    "Insufficient unexpired medication stock"
            );
        }

        int remainingQuantity = requestedQuantity;
        List<DispensingRecord> records = new ArrayList<>();

        for (MedicationInventory inventory : eligibleBatches) {

            if (remainingQuantity <= 0) {
                break;
            }

            int quantityFromBatch = Math.min(
                    inventory.getQuantityAvailable(),
                    remainingQuantity
            );

            inventory.setQuantityAvailable(
                    inventory.getQuantityAvailable() - quantityFromBatch
            );

            DispensingRecord record = new DispensingRecord(
                    prescriptionItem,
                    inventory,
                    branch,
                    receptionist,
                    quantityFromBatch
            );

            records.add(record);
            remainingQuantity -= quantityFromBatch;
        }

        List<DispensingRecord> savedRecords =
                dispensingRecordRepository.saveAllAndFlush(records);

        long updatedTotal = alreadyDispensed + requestedQuantity;

        if (updatedTotal == prescribedQuantity) {
            prescriptionItem.setDispensingStatus(
                    DispensingStatus.FULLY_DISPENSED
            );
        } else {
            prescriptionItem.setDispensingStatus(
                    DispensingStatus.PARTIALLY_DISPENSED
            );
        }

        prescriptionItemRepository.save(prescriptionItem);

        return savedRecords.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DispensingRecordResponse> getPrescriptionItemDispensingHistory(
            Long prescriptionItemId,
            UserAccount actor
    ) {
        if (prescriptionItemId == null) {
            throw new IllegalArgumentException(
                    "Prescription item ID is required"
            );
        }

        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException(
                    "Receptionist branch is unavailable"
            );
        }

        PrescriptionItem item = prescriptionItemRepository
                .findById(prescriptionItemId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Prescription item not found"
                ));

        if (item.getPrescription().getAppointment() == null
                || item.getPrescription().getAppointment().getBranch() == null
                || !item.getPrescription().getAppointment().getBranch()
                .getBranchId().equals(branch.getBranchId())) {
            throw new IllegalStateException(
                    "Prescription item does not belong to your branch"
            );
        }

        return dispensingRecordRepository
                .findAllByPrescriptionItemPrescriptionItemIdOrderByDispensedAtAsc(
                        prescriptionItemId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DispensingRecordResponse> getBranchDispensingHistory(
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException(
                    "Receptionist branch is unavailable"
            );
        }

        return dispensingRecordRepository
                .findAllByBranchBranchIdOrderByDispensedAtDesc(
                        branch.getBranchId()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Receptionist getActiveReceptionist(UserAccount actor) {
        if (actor == null || !actor.isActive()
                || actor.getRole() != UserRole.RECEPTIONIST) {
            throw new IllegalStateException(
                    "An active receptionist account is required"
            );
        }

        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .orElseThrow(() -> new IllegalStateException(
                        "Receptionist profile not found"
                ));

        if (!receptionist.isActive()) {
            throw new IllegalStateException(
                    "Receptionist account is inactive"
            );
        }

        return receptionist;
    }

    private DispensingRecordResponse toResponse(
            DispensingRecord record
    ) {
        DispensingRecordResponse response =
                new DispensingRecordResponse();

        PrescriptionItem item = record.getPrescriptionItem();
        MedicationInventory inventory = record.getInventory();

        response.setDispensingRecordId(
                record.getDispensingRecordId()
        );

        response.setPrescriptionItemId(
                item.getPrescriptionItemId()
        );

        response.setPrescriptionId(
                item.getPrescription().getPrescriptionId()
        );

        response.setMedicationId(
                item.getMedication().getMedicationId()
        );

        response.setMedicationName(
                item.getMedication().getMedicationName()
        );

        response.setMedicationUnit(
                item.getMedication().getUnit()
        );

        response.setInventoryId(
                inventory.getInventoryId()
        );

        response.setBatchNumber(
                inventory.getBatchNumber()
        );

        response.setBranchId(
                record.getBranch().getBranchId()
        );

        response.setBranchName(
                record.getBranch().getBranchName()
        );

        response.setReceptionistId(
                record.getReceptionist().getReceptionistId()
        );

        response.setReceptionistName(
                record.getReceptionist().getFullName()
        );

        response.setQuantityDispensed(
                record.getQuantityDispensed()
        );

        response.setDispensedAt(
                record.getDispensedAt()
        );

        return response;
    }
}
