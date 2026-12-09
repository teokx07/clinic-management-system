package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.InventoryForm;
import com.clinic.management.receptionist.workspace.entity.ClinicBranch;
import com.clinic.management.receptionist.workspace.entity.MedicalInventory;
import com.clinic.management.receptionist.workspace.repository.ClinicBranchRepository;
import com.clinic.management.receptionist.workspace.repository.MedicalInventoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Receptionist side of Medical Inventory: add, view, update, stock quantity, reorder level, monitoring, (de)activate. */
@Service
public class InventoryService {

    public static final int EXPIRY_WARNING_DAYS = 30;

    private final MedicalInventoryRepository repository;
    private final ClinicBranchRepository branchRepository;

    public InventoryService(MedicalInventoryRepository repository, ClinicBranchRepository branchRepository) {
        this.repository = repository;
        this.branchRepository = branchRepository;
    }

    @Transactional(readOnly = true)
    public List<MedicalInventory> search(String keyword, Long branchId, String status, String category,
                                         boolean lowStock, String expiry) {
        int activeFilter = "active".equalsIgnoreCase(status) ? 1 : "inactive".equalsIgnoreCase(status) ? 2 : 0;
        int expiryFilter = "expired".equalsIgnoreCase(expiry) ? 1 : "soon".equalsIgnoreCase(expiry) ? 2 : 0;
        LocalDate today = LocalDate.now();
        return repository.search(keyword == null ? "" : keyword.trim(), branchId == null ? 0 : branchId, activeFilter,
                category == null ? "" : category.trim(), lowStock ? 1 : 0, expiryFilter, today,
                today.plusDays(EXPIRY_WARNING_DAYS));
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return repository.findCategories();
    }

    @Transactional(readOnly = true)
    public MedicalInventory get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory item not found."));
    }

    @Transactional(readOnly = true)
    public String branchName(Long branchId) {
        return branchRepository.findById(branchId).map(ClinicBranch::getBranchName).orElse("Branch #" + branchId);
    }

    public InventoryForm toForm(MedicalInventory i) {
        InventoryForm f = new InventoryForm();
        f.setBranchId(i.getBranchId());
        f.setItemName(i.getItemName());
        f.setItemCategory(i.getItemCategory());
        f.setDescription(i.getDescription());
        f.setUnit(i.getUnit());
        f.setQuantityInStock(i.getQuantityInStock());
        f.setReorderLevel(i.getReorderLevel());
        f.setUnitCost(i.getUnitCost());
        f.setExpiryDate(i.getExpiryDate());
        return f;
    }

    public static boolean isLowStock(MedicalInventory i) {
        return i.getQuantityInStock() <= i.getReorderLevel();
    }

    public static boolean isExpired(MedicalInventory i) {
        return i.getExpiryDate() != null && i.getExpiryDate().isBefore(LocalDate.now());
    }

    public static boolean isExpiringSoon(MedicalInventory i) {
        return i.getExpiryDate() != null && !isExpired(i)
                && !i.getExpiryDate().isAfter(LocalDate.now().plusDays(EXPIRY_WARNING_DAYS));
    }

    @Transactional
    public MedicalInventory create(InventoryForm form) {
        checkBranch(form.getBranchId());
        MedicalInventory i = new MedicalInventory();
        apply(i, form);
        i.setActive(true);
        i.setCreatedAt(LocalDateTime.now());
        i.setUpdatedAt(i.getCreatedAt());
        return repository.save(i);
    }

    @Transactional
    public MedicalInventory update(Long id, InventoryForm form) {
        MedicalInventory i = get(id);
        if (!form.getBranchId().equals(i.getBranchId())) {
            checkBranch(form.getBranchId());
        }
        apply(i, form);
        i.setUpdatedAt(LocalDateTime.now());
        return repository.save(i);
    }

    /** Quick stock update (set the counted quantity). */
    @Transactional
    public MedicalInventory updateStock(Long id, Integer quantity) {
        if (quantity == null || quantity < 0 || quantity > 1_000_000) {
            throw new BusinessRuleException("Enter a quantity between 0 and 1,000,000.");
        }
        MedicalInventory i = get(id);
        i.setQuantityInStock(quantity);
        i.setUpdatedAt(LocalDateTime.now());
        return repository.save(i);
    }

    @Transactional
    public MedicalInventory updateReorderLevel(Long id, Integer level) {
        if (level == null || level < 0 || level > 1_000_000) {
            throw new BusinessRuleException("Enter a reorder level between 0 and 1,000,000.");
        }
        MedicalInventory i = get(id);
        i.setReorderLevel(level);
        i.setUpdatedAt(LocalDateTime.now());
        return repository.save(i);
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        MedicalInventory i = get(id);
        if (i.isActive() == active) {
            throw new BusinessRuleException("This item is already " + (active ? "active." : "inactive."));
        }
        i.setActive(active);
        i.setUpdatedAt(LocalDateTime.now());
        repository.save(i);
    }

    private void checkBranch(Long branchId) {
        ClinicBranch b = branchRepository.findById(branchId)
                .orElseThrow(() -> new BusinessRuleException("branchId", "The selected branch does not exist."));
        if (!b.isActive()) {
            throw new BusinessRuleException("branchId", "The selected branch is inactive.");
        }
    }

    private void apply(MedicalInventory i, InventoryForm f) {
        i.setBranchId(f.getBranchId());
        i.setItemName(f.getItemName().trim());
        i.setItemCategory(f.getItemCategory().trim());
        i.setDescription(f.getDescription() == null || f.getDescription().isBlank() ? null : f.getDescription().trim());
        i.setUnit(f.getUnit().trim());
        i.setQuantityInStock(f.getQuantityInStock());
        i.setReorderLevel(f.getReorderLevel());
        i.setUnitCost(f.getUnitCost());
        i.setExpiryDate(f.getExpiryDate());
    }
}
