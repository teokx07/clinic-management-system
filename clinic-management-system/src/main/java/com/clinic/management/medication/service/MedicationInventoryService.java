
package com.clinic.management.medication.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medication.dto.CreateMedicationInventoryRequest;
import com.clinic.management.medication.dto.MedicationInventoryResponse;
import com.clinic.management.medication.dto.UpdateMedicationInventoryRequest;
import com.clinic.management.medication.entity.Medication;
import com.clinic.management.medication.entity.MedicationInventory;
import com.clinic.management.medication.repository.MedicationInventoryRepository;
import com.clinic.management.medication.repository.MedicationRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class MedicationInventoryService {

    private final MedicationInventoryRepository medicationInventoryRepository;
    private final MedicationRepository medicationRepository;
    private final ReceptionistRepository receptionistRepository;

    public MedicationInventoryService(
            MedicationInventoryRepository medicationInventoryRepository,
            MedicationRepository medicationRepository,
            ReceptionistRepository receptionistRepository
    ) {
        this.medicationInventoryRepository = medicationInventoryRepository;
        this.medicationRepository = medicationRepository;
        this.receptionistRepository = receptionistRepository;
    }

    public MedicationInventoryResponse createInventory(
            CreateMedicationInventoryRequest request,
            UserAccount actor
    ) {
        if (request == null) {
            throw new IllegalArgumentException("Inventory request is required");
        }

        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable");
        }

        if (request.getExpiryDate() == null
                || request.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Medication expiry date cannot be in the past"
            );
        }

        if (request.getQuantityAvailable() < 0
                || request.getLowStockThreshold() < 0) {
            throw new IllegalArgumentException(
                    "Inventory quantities cannot be negative"
            );
        }

        Medication medication = medicationRepository
                .findByMedicationIdAndActiveTrue(request.getMedicationId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Active medication not found"
                ));

        MedicationInventory inventory = new MedicationInventory(
                branch,
                medication,
                request.getBatchNumber().trim(),
                request.getExpiryDate(),
                request.getQuantityAvailable(),
                request.getLowStockThreshold()
        );

        MedicationInventory savedInventory =
                medicationInventoryRepository.save(inventory);

        return toResponse(savedInventory);
    }

    public MedicationInventoryResponse updateInventory(
            Long inventoryId,
            UpdateMedicationInventoryRequest request,
            UserAccount actor
    ) {
        if (inventoryId == null || request == null) {
            throw new IllegalArgumentException(
                    "Inventory ID and update request are required"
            );
        }

        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable");
        }

        if (request.getQuantityAvailable() < 0
                || request.getLowStockThreshold() < 0) {
            throw new IllegalArgumentException(
                    "Inventory quantities cannot be negative"
            );
        }

        MedicationInventory inventory = medicationInventoryRepository
                .findByIdAndBranchForUpdate(
                        inventoryId,
                        branch.getBranchId()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Inventory batch not found in your branch"
                ));

        inventory.setQuantityAvailable(request.getQuantityAvailable());
        inventory.setLowStockThreshold(request.getLowStockThreshold());

        return toResponse(
                medicationInventoryRepository.save(inventory)
        );
    }

    @Transactional(readOnly = true)
    public List<MedicationInventoryResponse> getBranchInventory(
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable");
        }

        return medicationInventoryRepository
                .findAllByBranchBranchIdOrderByExpiryDateAsc(
                        branch.getBranchId()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MedicationInventoryResponse> getMedicationInventory(
            Long medicationId,
            UserAccount actor
    ) {
        if (medicationId == null) {
            throw new IllegalArgumentException("Medication ID is required");
        }

        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable");
        }

        return medicationInventoryRepository
                .findAllByBranchBranchIdAndMedicationMedicationIdOrderByExpiryDateAsc(
                        branch.getBranchId(),
                        medicationId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MedicationInventoryResponse> getLowStockInventory(
            UserAccount actor
    ) {
        return getBranchInventory(actor)
                .stream()
                .filter(MedicationInventoryResponse::isLowStock)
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

    private MedicationInventoryResponse toResponse(
            MedicationInventory inventory
    ) {
        MedicationInventoryResponse response =
                new MedicationInventoryResponse();

        response.setInventoryId(inventory.getInventoryId());

        response.setBranchId(
                inventory.getBranch().getBranchId()
        );
        response.setBranchName(
                inventory.getBranch().getBranchName()
        );

        response.setMedicationId(
                inventory.getMedication().getMedicationId()
        );
        response.setMedicationName(
                inventory.getMedication().getMedicationName()
        );
        response.setMedicationUnit(
                inventory.getMedication().getUnit()
        );

        response.setBatchNumber(inventory.getBatchNumber());
        response.setExpiryDate(inventory.getExpiryDate());
        response.setQuantityAvailable(inventory.getQuantityAvailable());
        response.setLowStockThreshold(inventory.getLowStockThreshold());

        response.setLowStock(
                inventory.getQuantityAvailable()
                        <= inventory.getLowStockThreshold()
        );

        response.setCreatedAt(inventory.getCreatedAt());
        response.setUpdatedAt(inventory.getUpdatedAt());

        return response;
    }
}
