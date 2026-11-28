package com.medistock.medistock.dto.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BillingResponse(
        Long id,
        String billNumber,
        String customerName,
        String customerPhone,
        String paymentMethod,
        BigDecimal subtotal,
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        BigDecimal taxableAmount,
        BigDecimal taxPercent,
        BigDecimal taxAmount,
        BigDecimal grandTotal,
        String notes,
        String billedBy,
        LocalDateTime createdAt,
        List<BillingItemResponse> items
) {}
