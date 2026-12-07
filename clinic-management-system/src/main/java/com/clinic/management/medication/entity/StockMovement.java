package com.clinic.management.medication.entity;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.StockMovementType;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "stock_movement_id")
    private Long stockMovementId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_id", nullable = false)
    private MedicationInventory inventory;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receptionist_id", nullable = false)
    private Receptionist receptionist;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private StockMovementType movementType;

    @Column(name = "quantity_before", nullable = false)
    private int quantityBefore;

    @Column(name = "quantity_change", nullable = false)
    private int quantityChange;

    @Column(name = "quantity_after", nullable = false)
    private int quantityAfter;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public StockMovement() {
    }

    public StockMovement(
            MedicationInventory inventory,
            Branch branch,
            Receptionist receptionist,
            StockMovementType movementType,
            int quantityBefore,
            int quantityChange,
            int quantityAfter,
            String reason
    ) {
        this.inventory = inventory;
        this.branch = branch;
        this.receptionist = receptionist;
        this.movementType = movementType;
        this.quantityBefore = quantityBefore;
        this.quantityChange = quantityChange;
        this.quantityAfter = quantityAfter;
        this.reason = reason;
    }

    public Long getStockMovementId() { return stockMovementId; }
    public MedicationInventory getInventory() { return inventory; }
    public Branch getBranch() { return branch; }
    public Receptionist getReceptionist() { return receptionist; }
    public StockMovementType getMovementType() { return movementType; }
    public int getQuantityBefore() { return quantityBefore; }
    public int getQuantityChange() { return quantityChange; }
    public int getQuantityAfter() { return quantityAfter; }
    public String getReason() { return reason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
