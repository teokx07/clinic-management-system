package com.clinic.management.medication.controller;

import com.clinic.management.medication.dto.CreateMedicationInventoryRequest;
import com.clinic.management.medication.dto.MedicationInventoryResponse;
import com.clinic.management.medication.dto.StockMovementResponse;
import com.clinic.management.medication.dto.UpdateMedicationInventoryRequest;
import com.clinic.management.medication.service.MedicationInventoryService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receptionist/inventory")
public class MedicationInventoryController {

    private final MedicationInventoryService inventoryService;

    public MedicationInventoryController(MedicationInventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<MedicationInventoryResponse> getBranchInventory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getBranchInventory(userDetails.getUserAccount());
    }

    @GetMapping("/low-stock")
    public List<MedicationInventoryResponse> getLowStockInventory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getLowStockInventory(userDetails.getUserAccount());
    }

    @GetMapping("/expired")
    public List<MedicationInventoryResponse> getExpiredInventory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getExpiredInventory(userDetails.getUserAccount());
    }

    @GetMapping("/expiring")
    public List<MedicationInventoryResponse> getExpiringInventory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getExpiringInventory(userDetails.getUserAccount());
    }

    @GetMapping("/medications/{medicationId}")
    public List<MedicationInventoryResponse> getMedicationInventory(
            @PathVariable Long medicationId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getMedicationInventory(
                medicationId, userDetails.getUserAccount()
        );
    }

    @PostMapping
    public MedicationInventoryResponse createInventory(
            @Valid @RequestBody CreateMedicationInventoryRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.createInventory(request, userDetails.getUserAccount());
    }

    @PutMapping("/{inventoryId}")
    public MedicationInventoryResponse updateInventory(
            @PathVariable Long inventoryId,
            @Valid @RequestBody UpdateMedicationInventoryRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.updateInventory(
                inventoryId, request, userDetails.getUserAccount()
        );
    }

    @PostMapping("/{inventoryId}/write-off-expired")
    public MedicationInventoryResponse writeOffExpiredInventory(
            @PathVariable Long inventoryId,
            @RequestParam String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.writeOffExpiredInventory(
                inventoryId, reason, userDetails.getUserAccount()
        );
    }

    @GetMapping("/stock-movements")
    public List<StockMovementResponse> getStockMovements(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getBranchStockMovementHistory(userDetails.getUserAccount());
    }

    @GetMapping("/{inventoryId}/stock-movements")
    public List<StockMovementResponse> getInventoryStockMovements(
            @PathVariable Long inventoryId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return inventoryService.getInventoryStockMovementHistory(
                inventoryId, userDetails.getUserAccount()
        );
    }
}
