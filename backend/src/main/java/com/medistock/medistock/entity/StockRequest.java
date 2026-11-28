package com.medistock.medistock.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_requests", indexes = {
        @Index(name = "idx_stock_request_status", columnList = "status"),
        @Index(name = "idx_stock_request_supplier", columnList = "supplier_id"),
        @Index(name = "idx_stock_request_stock_item", columnList = "stock_item_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StockRequest {
    public enum Status { REQUESTED, APPROVED, ORDERED, PARTIALLY_RECEIVED, RECEIVED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_item_id", nullable = false)
    private Long stockItemId;
    @Column(name = "medicine_code", nullable = false, length = 30)
    private String medicineCode;
    @Column(name = "medicine_name", nullable = false, length = 180)
    private String medicineName;
    @Column(name = "supplier_id")
    private Long supplierId;
    @Column(name = "supplier_name", length = 150)
    private String supplierName;
    @Column(name = "requested_quantity", nullable = false)
    private Integer requestedQuantity;
    @Column(name = "received_quantity", nullable = false)
    @Builder.Default
    private Integer receivedQuantity = 0;
    @Column(length = 30)
    private String unit;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Status status = Status.REQUESTED;
    @Column(length = 600)
    private String notes;
    @Column(name = "requested_by", length = 180)
    private String requestedBy;
    @Column(name = "approved_by", length = 180)
    private String approvedBy;
    @Column(name = "ordered_by", length = 180)
    private String orderedBy;
    @Column(name = "received_by", length = 180)
    private String receivedBy;
    @Column(name = "requested_at", nullable = false, updatable = false)
    private LocalDateTime requestedAt;
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;
    @Column(name = "ordered_at")
    private LocalDateTime orderedAt;
    @Column(name = "received_at")
    private LocalDateTime receivedAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        requestedAt = now; updatedAt = now;
        if (receivedQuantity == null) receivedQuantity = 0;
        if (status == null) status = Status.REQUESTED;
    }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
}
