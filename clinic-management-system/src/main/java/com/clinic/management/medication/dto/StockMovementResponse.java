package com.clinic.management.medication.dto;

import com.clinic.management.common.enums.StockMovementType;

import java.time.LocalDateTime;

public record StockMovementResponse(
        Long stockMovementId,
        Long inventoryId,
        String medicationName,
        String batchNumber,
        StockMovementType movementType,
        int quantityBefore,
        int quantityChange,
        int quantityAfter,
        String reason,
        String receptionistName,
        LocalDateTime createdAt
) {
}
