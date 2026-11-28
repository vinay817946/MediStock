package com.medistock.medistock.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements", indexes = {
        @Index(name = "idx_movement_stock", columnList = "stock_item_id"),
        @Index(name = "idx_movement_created", columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StockMovement {
    public enum Type { ADJUSTMENT, RECEIPT, ISSUE, RETURN, DAMAGE, EXPIRED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "stock_item_id", nullable = false)
    private Long stockItemId;
    @Column(name = "medicine_code", nullable = false, length = 30)
    private String medicineCode;
    @Column(name = "medicine_name", nullable = false, length = 180)
    private String medicineName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Type type;
    @Column(name = "quantity_before", nullable = false)
    private Integer quantityBefore;
    @Column(name = "quantity_change", nullable = false)
    private Integer quantityChange;
    @Column(name = "quantity_after", nullable = false)
    private Integer quantityAfter;
    @Column(length = 500)
    private String reason;
    @Column(name = "reference_type", length = 50)
    private String referenceType;
    @Column(name = "reference_id")
    private Long referenceId;
    @Column(name = "performed_by", nullable = false, length = 180)
    private String performedBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (performedBy == null || performedBy.isBlank()) performedBy = "SYSTEM";
    }
}
