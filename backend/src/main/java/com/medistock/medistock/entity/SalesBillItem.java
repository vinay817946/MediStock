package com.medistock.medistock.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_bill_items", indexes = {
        @Index(name = "idx_sales_bill_item_bill", columnList = "bill_id"),
        @Index(name = "idx_sales_bill_item_stock", columnList = "stock_item_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SalesBillItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private SalesBill bill;

    @Column(name = "stock_item_id", nullable = false)
    private Long stockItemId;

    @Column(name = "medicine_code", nullable = false, length = 30)
    private String medicineCode;

    @Column(name = "medicine_name", nullable = false, length = 180)
    private String medicineName;

    @Column(name = "batch_number", length = 60)
    private String batchNumber;

    @Column(length = 30)
    private String unit;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineSubtotal;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;
}
