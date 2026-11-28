package com.medistock.medistock.dto.billing;

import java.math.BigDecimal;

public record BillingItemResponse(
        Long id,
        Long stockItemId,
        String medicineCode,
        String medicineName,
        String batchNumber,
        String unit,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineSubtotal,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal lineTotal
) {}
