
package com.clinic.management.billing.entity;

import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.common.enums.BillItemType;
import com.clinic.management.prescription.entity.DispensingRecord;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bill_items")
public class BillItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bill_item_id")
    private Long billItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 30)
    private BillItemType itemType;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordered_test_id")
    private OrderedTest orderedTest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dispensing_record_id")
    private DispensingRecord dispensingRecord;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected BillItem() {
    }

    public BillItem(
            Bill bill,
            String description,
            BillItemType itemType,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal,
            OrderedTest orderedTest,
            DispensingRecord dispensingRecord
    ) {
        this.bill = bill;
        this.description = description;
        this.itemType = itemType;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
        this.orderedTest = orderedTest;
        this.dispensingRecord = dispensingRecord;
    }

    public Long getBillItemId() {
        return billItemId;
    }

    public Bill getBill() {
        return bill;
    }

    public void setBill(Bill bill) {
        this.bill = bill;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BillItemType getItemType() {
        return itemType;
    }

    public void setItemType(BillItemType itemType) {
        this.itemType = itemType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public OrderedTest getOrderedTest() {
        return orderedTest;
    }

    public void setOrderedTest(OrderedTest orderedTest) {
        this.orderedTest = orderedTest;
    }

    public DispensingRecord getDispensingRecord() {
        return dispensingRecord;
    }

    public void setDispensingRecord(DispensingRecord dispensingRecord) {
        this.dispensingRecord = dispensingRecord;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
