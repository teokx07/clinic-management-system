
package com.clinic.management.medication.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.common.enums.StockMovementType;
import com.clinic.management.medication.dto.CreateMedicationInventoryRequest;
import com.clinic.management.medication.dto.MedicationInventoryResponse;
import com.clinic.management.medication.dto.UpdateMedicationInventoryRequest;
import com.clinic.management.medication.entity.Medication;
import com.clinic.management.medication.entity.MedicationInventory;
import com.clinic.management.medication.entity.StockMovement;
import com.clinic.management.medication.repository.StockMovementRepository;
import com.clinic.management.medication.dto.StockMovementResponse;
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
    private final StockMovementRepository stockMovementRepository;

    public MedicationInventoryService(
            MedicationInventoryRepository medicationInventoryRepository,
            MedicationRepository medicationRepository,
            ReceptionistRepository receptionistRepository,
            StockMovementRepository stockMovementRepository
    ) {
        this.medicationInventoryRepository = medicationInventoryRepository;
        this.medicationRepository = medicationRepository;
        this.receptionistRepository = receptionistRepository;
        this.stockMovementRepository = stockMovementRepository;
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
                medicationInventoryRepository.saveAndFlush(inventory);

        if (savedInventory.getQuantityAvailable() > 0) {
            stockMovementRepository.save(new StockMovement(
                    savedInventory,
                    branch,
                    receptionist,
                    StockMovementType.STOCK_ADDED,
                    0,
                    savedInventory.getQuantityAvailable(),
                    savedInventory.getQuantityAvailable(),
                    normalizeReason(request.getReason(), "Initial stock received")
            ));
        }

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

        int oldQuantity = inventory.getQuantityAvailable();
        int newQuantity = request.getQuantityAvailable();
        if (inventory.getExpiryDate().isBefore(LocalDate.now())
                && newQuantity != oldQuantity) {
            throw new IllegalArgumentException(
                    "Expired stock must be written off instead of adjusted."
            );
        }
        int quantityChange = newQuantity - oldQuantity;
        inventory.setQuantityAvailable(newQuantity);
        inventory.setLowStockThreshold(request.getLowStockThreshold());

        MedicationInventory savedInventory =
                medicationInventoryRepository.saveAndFlush(inventory);

        if (quantityChange != 0) {
            StockMovementType movementType = StockMovementType.STOCK_ADJUSTED;
            stockMovementRepository.save(new StockMovement(
                    savedInventory,
                    branch,
                    receptionist,
                    movementType,
                    oldQuantity,
                    quantityChange,
                    newQuantity,
                    normalizeReason(request.getReason(), "Inventory quantity adjusted")
            ));
        }

        return toResponse(savedInventory);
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

    public MedicationInventoryResponse writeOffExpiredInventory(
            Long inventoryId,
            String reason,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);
        Branch branch = receptionist.getBranch();
        if (reason == null || reason.isBlank() || reason.trim().length() > 255) {
            throw new IllegalArgumentException(
                    "A write-off reason of up to 255 characters is required."
            );
        }
        MedicationInventory inventory = medicationInventoryRepository
                .findByIdAndBranchForUpdate(inventoryId, branch.getBranchId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Inventory batch not found in your branch."
                ));
        if (!inventory.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Only expired inventory can be written off."
            );
        }
        int oldQuantity = inventory.getQuantityAvailable();
        if (oldQuantity <= 0) {
            throw new IllegalArgumentException(
                    "This expired batch has no remaining stock."
            );
        }
        inventory.setQuantityAvailable(0);
        MedicationInventory saved = medicationInventoryRepository.saveAndFlush(inventory);
        stockMovementRepository.save(new StockMovement(
                saved, branch, receptionist,
                StockMovementType.EXPIRED_WRITTEN_OFF,
                oldQuantity, -oldQuantity, 0, reason.trim()
        ));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getBranchStockMovementHistory(UserAccount actor) {
        Receptionist receptionist = getActiveReceptionist(actor);
        return stockMovementRepository
                .findAllByBranchBranchIdOrderByCreatedAtDesc(
                        receptionist.getBranch().getBranchId()
                )
                .stream().map(this::toStockMovementResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getInventoryStockMovementHistory(
            Long inventoryId,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);
        medicationInventoryRepository.findByInventoryIdAndBranchBranchId(
                inventoryId, receptionist.getBranch().getBranchId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Inventory batch not found in your branch."
        ));
        return stockMovementRepository
                .findAllByInventoryInventoryIdOrderByCreatedAtDesc(inventoryId)
                .stream().map(this::toStockMovementResponse).toList();
    }

    private StockMovementResponse toStockMovementResponse(StockMovement movement) {
        return new StockMovementResponse(
                movement.getStockMovementId(),
                movement.getInventory().getInventoryId(),
                movement.getInventory().getMedication().getMedicationName(),
                movement.getInventory().getBatchNumber(),
                movement.getMovementType(),
                movement.getQuantityBefore(),
                movement.getQuantityChange(),
                movement.getQuantityAfter(),
                movement.getReason(),
                movement.getReceptionist().getFullName(),
                movement.getCreatedAt()
        );
    }

    private String normalizeReason(String reason, String fallback) {
        return reason == null || reason.isBlank() ? fallback : reason.trim();
    }

    @Transactional(readOnly = true)
    public List<MedicationInventoryResponse> getExpiredInventory(UserAccount actor) {
        return getBranchInventory(actor).stream()
                .filter(item -> item.getExpiryDate().isBefore(LocalDate.now()))
                .filter(item -> item.getQuantityAvailable() > 0)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MedicationInventoryResponse> getExpiringInventory(UserAccount actor) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(30);
        return getBranchInventory(actor).stream()
                .filter(item -> !item.getExpiryDate().isBefore(today)
                        && !item.getExpiryDate().isAfter(cutoff))
                .filter(item -> item.getQuantityAvailable() > 0)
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
        if (receptionist.getBranch() == null || !receptionist.getBranch().isActive()) {
            throw new IllegalStateException(
                    "Receptionist branch is unavailable."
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
