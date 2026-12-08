package com.clinic.management.prescription.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.DispensingStatus;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.common.enums.StockMovementType;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medication.entity.MedicationInventory;
import com.clinic.management.medication.entity.StockMovement;
import com.clinic.management.medication.repository.MedicationInventoryRepository;
import com.clinic.management.medication.repository.StockMovementRepository;
import com.clinic.management.prescription.dto.DispensingRecordResponse;
import com.clinic.management.prescription.dto.PrescriptionResponse;
import com.clinic.management.prescription.dto.PrescriptionItemResponse;
import com.clinic.management.prescription.entity.DispensingRecord;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.entity.PrescriptionItem;
import com.clinic.management.prescription.repository.DispensingRecordRepository;
import com.clinic.management.prescription.repository.PrescriptionItemRepository;
import com.clinic.management.prescription.repository.PrescriptionRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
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
    private final PrescriptionRepository prescriptionRepository;
    private final StockMovementRepository stockMovementRepository;

    public DispensingService(
            DispensingRecordRepository dispensingRecordRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            MedicationInventoryRepository medicationInventoryRepository,
            ReceptionistRepository receptionistRepository,
            PrescriptionRepository prescriptionRepository,
            StockMovementRepository stockMovementRepository
    ) {
        this.dispensingRecordRepository = dispensingRecordRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.medicationInventoryRepository = medicationInventoryRepository;
        this.receptionistRepository = receptionistRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    public List<DispensingRecordResponse> dispensePrescription(
            Long prescriptionId,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        if (prescriptionId == null) {
            throw new IllegalArgumentException(
                    "Prescription ID is required."
            );
        }

        Prescription prescription = prescriptionRepository
                .findById(prescriptionId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Prescription not found."
                ));

        if (!prescription.isCurrent()
                || prescription.getPrescriptionStatus() != PrescriptionStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Only a saved current active prescription can be dispensed."
            );
        }

        Branch branch = prescription.getAppointment() == null
                ? null : prescription.getAppointment().getBranch();
        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException(
                    "The prescription branch is unavailable."
            );
        }

        if (!branch.getBranchId().equals(receptionist.getBranch().getBranchId())) {
            throw new AccessDeniedException(
                    "You can only dispense prescriptions belonging to your branch."
            );
        }

        List<PrescriptionItem> items = prescriptionItemRepository
                .findAllByPrescriptionPrescriptionId(prescription.getPrescriptionId());
        List<DispensingRecord> createdRecords = new ArrayList<>();
        List<StockMovement> stockMovements = new ArrayList<>();

        for (PrescriptionItem itemSummary : items) {
            PrescriptionItem item = prescriptionItemRepository
                    .findByIdForUpdate(itemSummary.getPrescriptionItemId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Prescription item could not be locked."
                    ));

            if (!item.getPrescription().getPrescriptionId()
                    .equals(prescription.getPrescriptionId())) {
                throw new AccessDeniedException(
                        "Prescription item does not belong to this prescription."
                );
            }

            long alreadyDispensed = dispensingRecordRepository
                    .getTotalQuantityDispensed(item.getPrescriptionItemId());
            int remainingPrescribed = item.getPrescribedQuantity()
                    - Math.toIntExact(alreadyDispensed);

            if (remainingPrescribed <= 0) {
                item.setDispensingStatus(DispensingStatus.FULLY_DISPENSED);
                continue;
            }

            if (item.getMedication() == null || !item.getMedication().isActive()) {
                item.setDispensingStatus(alreadyDispensed == 0
                        ? DispensingStatus.NOT_DISPENSED
                        : DispensingStatus.PARTIALLY_DISPENSED);
                continue;
            }

            List<MedicationInventory> batches = medicationInventoryRepository
                    .findEligibleBatchesForUpdate(
                            branch.getBranchId(),
                            item.getMedication().getMedicationId(),
                            LocalDate.now()
                    );

            long availableQuantity = batches.stream()
                    .mapToLong(MedicationInventory::getQuantityAvailable)
                    .sum();

            if (availableQuantity < remainingPrescribed) {
                item.setDispensingStatus(alreadyDispensed > 0
                        ? DispensingStatus.PARTIALLY_DISPENSED
                        : DispensingStatus.NOT_DISPENSED);
                continue;
            }

            int remainingToDispense = remainingPrescribed;
            for (MedicationInventory batch : batches) {
                if (remainingToDispense <= 0) {
                    break;
                }

                int quantity = Math.min(
                        batch.getQuantityAvailable(),
                        remainingToDispense
                );
                if (quantity <= 0) {
                    continue;
                }

                int quantityBefore = batch.getQuantityAvailable();
                int quantityAfter = quantityBefore - quantity;

                batch.setQuantityAvailable(quantityAfter);

                createdRecords.add(new DispensingRecord(
                        item, batch, branch, receptionist, quantity
                ));

                stockMovements.add(new StockMovement(
                        batch,
                        branch,
                        receptionist,
                        StockMovementType.STOCK_REDUCED,
                        quantityBefore,
                        -quantity,
                        quantityAfter,
                        "Medication dispensed for prescription #"
                                + prescription.getPrescriptionId()
                ));
                remainingToDispense -= quantity;
            }

            int updatedTotal = Math.toIntExact(alreadyDispensed)
                    + remainingPrescribed - remainingToDispense;
            if (updatedTotal >= item.getPrescribedQuantity()) {
                item.setDispensingStatus(DispensingStatus.FULLY_DISPENSED);
            } else if (updatedTotal > 0) {
                item.setDispensingStatus(DispensingStatus.PARTIALLY_DISPENSED);
            } else {
                item.setDispensingStatus(DispensingStatus.NOT_DISPENSED);
            }
        }

        if (createdRecords.isEmpty()) {
            return List.of();
        }

        stockMovementRepository.saveAllAndFlush(stockMovements);

        return dispensingRecordRepository.saveAllAndFlush(createdRecords)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DispensingRecordResponse> getPrescriptionItemDispensingHistory(
            Long prescriptionItemId,
            UserAccount actor
    ) {
        if (prescriptionItemId == null) {
            throw new IllegalArgumentException("Prescription item ID is required.");
        }
        Receptionist receptionist = getActiveReceptionist(actor);
        PrescriptionItem item = prescriptionItemRepository.findById(prescriptionItemId)
                .orElseThrow(() -> new EntityNotFoundException("Prescription item not found."));
        if (!item.getPrescription().getAppointment().getBranch().getBranchId()
                .equals(receptionist.getBranch().getBranchId())) {
            throw new AccessDeniedException(
                    "Prescription item does not belong to your branch."
            );
        }
        return dispensingRecordRepository
                .findAllByPrescriptionItemPrescriptionItemIdOrderByDispensedAtAsc(
                        prescriptionItemId
                )
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DispensingRecordResponse> getBranchDispensingHistory(UserAccount actor) {
        Receptionist receptionist = getActiveReceptionist(actor);
        return dispensingRecordRepository
                .findAllByBranchBranchIdOrderByDispensedAtDesc(
                        receptionist.getBranch().getBranchId()
                )
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getBranchPrescriptionsForDispensing(
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        return prescriptionRepository
                .findAllByAppointmentBranchBranchIdAndCurrentTrueAndPrescriptionStatusOrderByCreatedAtAsc(
                        receptionist.getBranch().getBranchId(),
                        PrescriptionStatus.ACTIVE
                )
                .stream()
                .map(this::toPrescriptionResponse)
                .filter(response ->
                        response.getItems() != null
                                && response.getItems().stream().anyMatch(item ->
                                item.getDispensingStatus()
                                        != DispensingStatus.FULLY_DISPENSED
                        )
                )
                .toList();
    }

    private Receptionist getActiveReceptionist(UserAccount actor) {
        if (actor == null || !actor.isActive() || actor.getRole() != UserRole.RECEPTIONIST) {
            throw new AccessDeniedException(
                    "An active receptionist account is required."
            );
        }
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Receptionist::isActive)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Active Receptionist profile not found."
                ));
        if (receptionist.getBranch() == null || !receptionist.getBranch().isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable.");
        }
        return receptionist;
    }

    private PrescriptionResponse toPrescriptionResponse(
            Prescription prescription
    ) {
        PrescriptionResponse response = new PrescriptionResponse();

        response.setPrescriptionId(prescription.getPrescriptionId());
        response.setAppointmentId(
                prescription.getAppointment().getAppointmentId()
        );
        response.setMedicalRecordId(
                prescription.getMedicalRecord().getMedicalRecordId()
        );
        response.setDoctorId(prescription.getDoctor().getDoctorId());
        response.setDoctorName(prescription.getDoctor().getFullName());
        response.setVersionNumber(prescription.getVersionNumber());
        response.setCurrent(prescription.isCurrent());
        response.setPrescriptionStatus(prescription.getPrescriptionStatus());
        response.setChangeReason(prescription.getChangeReason());
        response.setCreatedAt(prescription.getCreatedAt());
        response.setCancelledAt(prescription.getCancelledAt());

        List<PrescriptionItemResponse> items =
                prescriptionItemRepository
                        .findAllByPrescriptionPrescriptionId(
                                prescription.getPrescriptionId()
                        )
                        .stream()
                        .map(this::toPrescriptionItemResponse)
                        .toList();

        response.setItems(items);

        return response;
    }

    private PrescriptionItemResponse toPrescriptionItemResponse(
            PrescriptionItem item
    ) {
        PrescriptionItemResponse response = new PrescriptionItemResponse();

        response.setPrescriptionItemId(item.getPrescriptionItemId());
        response.setMedicationId(item.getMedication().getMedicationId());
        response.setMedicationName(item.getMedication().getMedicationName());
        response.setMedicationUnit(item.getMedication().getUnit());
        response.setDosage(item.getDosage());
        response.setFrequency(item.getFrequency());
        response.setDurationDays(item.getDurationDays());
        response.setPrescribedQuantity(item.getPrescribedQuantity());
        response.setInstructions(item.getInstructions());
        response.setDispensingStatus(item.getDispensingStatus());
        response.setCreatedAt(item.getCreatedAt());

        return response;
    }

    private DispensingRecordResponse toResponse(DispensingRecord record) {
        DispensingRecordResponse response = new DispensingRecordResponse();
        PrescriptionItem item = record.getPrescriptionItem();
        MedicationInventory inventory = record.getInventory();
        response.setDispensingRecordId(record.getDispensingRecordId());
        response.setPrescriptionItemId(item.getPrescriptionItemId());
        response.setPrescriptionId(item.getPrescription().getPrescriptionId());
        response.setMedicationId(item.getMedication().getMedicationId());
        response.setMedicationName(item.getMedication().getMedicationName());
        response.setMedicationUnit(item.getMedication().getUnit());
        response.setInventoryId(inventory.getInventoryId());
        response.setBatchNumber(inventory.getBatchNumber());
        response.setBranchId(record.getBranch().getBranchId());
        response.setBranchName(record.getBranch().getBranchName());
        if (record.getReceptionist() != null) {
            response.setReceptionistId(record.getReceptionist().getReceptionistId());
            response.setReceptionistName(record.getReceptionist().getFullName());
        }
        response.setQuantityDispensed(record.getQuantityDispensed());
        response.setDispensedAt(record.getDispensedAt());
        return response;
    }
}
