package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.medication.dto.CreateMedicationInventoryRequest;
import com.clinic.management.medication.dto.MedicationInventoryResponse;
import com.clinic.management.medication.dto.MedicationRequest;
import com.clinic.management.medication.dto.MedicationResponse;
import com.clinic.management.medication.dto.StockMovementResponse;
import com.clinic.management.medication.dto.UpdateMedicationInventoryRequest;
import com.clinic.management.medication.service.MedicationInventoryService;
import com.clinic.management.medication.service.MedicationService;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.InventoryForm;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Receptionist side of Medical Inventory. It uses the team's real stock tables
 * (medications, medication_inventory, stock_movements) through the team's services,
 * so stock added here is the same stock that Dispensing and the Doctor pages use.
 * Stock is always for the receptionist's own branch.
 */
@Service
public class InventoryService {

    public static final int EXPIRY_WARNING_DAYS = 30;

    private final MedicationInventoryService inventoryService;
    private final MedicationService medicationService;

    public InventoryService(MedicationInventoryService inventoryService, MedicationService medicationService) {
        this.inventoryService = inventoryService;
        this.medicationService = medicationService;
    }

    public List<MedicationInventoryResponse> search(UserAccount actor, String keyword, boolean lowStock,
                                                    String expiry) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now();
        return call(() -> inventoryService.getBranchInventory(actor)).stream()
                .filter(i -> k.isEmpty()
                        || (i.getMedicationName() != null && i.getMedicationName().toLowerCase(Locale.ROOT).contains(k))
                        || (i.getBatchNumber() != null && i.getBatchNumber().toLowerCase(Locale.ROOT).contains(k))
                        || String.valueOf(i.getInventoryId()).equals(k))
                .filter(i -> !lowStock || i.isLowStock())
                .filter(i -> "expired".equalsIgnoreCase(expiry) ? isExpired(i)
                        : "soon".equalsIgnoreCase(expiry) ? isExpiringSoon(i) : true)
                .toList();
    }

    public MedicationInventoryResponse get(UserAccount actor, Long id) {
        return call(() -> inventoryService.getBranchInventory(actor)).stream()
                .filter(i -> i.getInventoryId().equals(id)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock batch not found."));
    }

    public List<StockMovementResponse> movements(UserAccount actor, Long id) {
        return call(() -> inventoryService.getInventoryStockMovementHistory(id, actor));
    }

    public List<MedicationResponse> activeMedications(UserAccount actor) {
        return call(() -> medicationService.getActiveMedications(actor));
    }

    public InventoryForm toForm(MedicationInventoryResponse i) {
        InventoryForm f = new InventoryForm();
        f.setMedicationId(i.getMedicationId());
        f.setMedicationName(i.getMedicationName());
        f.setUnit(i.getMedicationUnit());
        f.setBatchNumber(i.getBatchNumber());
        f.setExpiryDate(i.getExpiryDate());
        f.setQuantityAvailable(i.getQuantityAvailable());
        f.setLowStockThreshold(i.getLowStockThreshold());
        return f;
    }

    public static boolean isExpired(MedicationInventoryResponse i) {
        return i.getExpiryDate() != null && i.getExpiryDate().isBefore(LocalDate.now());
    }

    public static boolean isExpiringSoon(MedicationInventoryResponse i) {
        return i.getExpiryDate() != null && !isExpired(i)
                && !i.getExpiryDate().isAfter(LocalDate.now().plusDays(EXPIRY_WARNING_DAYS));
    }

    /** One transaction: if the stock batch fails, a newly created medicine is rolled back too. */
    @Transactional
    public MedicationInventoryResponse create(UserAccount actor, InventoryForm f) {
        if (f.getBatchNumber() == null || f.getBatchNumber().isBlank()) {
            throw new BusinessRuleException("batchNumber", "Batch number is required.");
        }
        if (f.getExpiryDate() == null) {
            throw new BusinessRuleException("expiryDate", "Expiry date is required.");
        }
        Long medicationId = f.getMedicationId();
        if (f.isNewMedication()) {
            if (f.getMedicationName() == null || f.getMedicationName().isBlank()) {
                throw new BusinessRuleException("medicationName", "Medicine name is required.");
            }
            if (f.getUnit() == null || f.getUnit().isBlank()) {
                throw new BusinessRuleException("unit", "Unit is required (e.g. box, bottle, tablet).");
            }
            if (f.getStandardPrice() == null) {
                throw new BusinessRuleException("standardPrice", "Price is required.");
            }
            MedicationResponse created = call(() -> medicationService.createMedication(new MedicationRequest(
                    f.getMedicationName().trim(), f.getDescription(), f.getUnit().trim(), f.getStandardPrice()), actor));
            medicationId = created.medicationId();
        } else if (medicationId == null) {
            throw new BusinessRuleException("medicationId", "Select a medicine, or tick 'New medicine'.");
        }
        CreateMedicationInventoryRequest r = new CreateMedicationInventoryRequest();
        final Long checkId = medicationId;
        final String batch = f.getBatchNumber().trim();
        if (!f.isNewMedication() && call(() -> inventoryService.getBranchInventory(actor)).stream()
                .anyMatch(i -> checkId.equals(i.getMedicationId())
                        && batch.equalsIgnoreCase(i.getBatchNumber()))) {
            throw new BusinessRuleException("batchNumber", "This batch number already exists for this medicine in your "
                    + "branch. Open the existing batch and edit its quantity instead.");
        }
        r.setMedicationId(medicationId);
        r.setBatchNumber(f.getBatchNumber().trim());
        r.setExpiryDate(f.getExpiryDate());
        r.setQuantityAvailable(f.getQuantityAvailable());
        r.setLowStockThreshold(f.getLowStockThreshold());
        r.setReason(f.getReason());
        return call(() -> inventoryService.createInventory(r, actor));
    }

    /** Edit = set the counted quantity and the low-stock threshold (the batch itself is never rewritten). */
    public MedicationInventoryResponse update(UserAccount actor, Long id, InventoryForm f) {
        UpdateMedicationInventoryRequest r = new UpdateMedicationInventoryRequest();
        r.setQuantityAvailable(f.getQuantityAvailable());
        r.setLowStockThreshold(f.getLowStockThreshold());
        r.setReason(f.getReason());
        return call(() -> inventoryService.updateInventory(id, r, actor));
    }

    public MedicationInventoryResponse writeOff(UserAccount actor, Long id, String reason) {
        return call(() -> inventoryService.writeOffExpiredInventory(id, reason, actor));
    }

    /** The team's services report problems with IllegalArgument/IllegalState; show them as normal form messages. */
    private <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BusinessRuleException(ex.getMessage());
        }
    }
}
