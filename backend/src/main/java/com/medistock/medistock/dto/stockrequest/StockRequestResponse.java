package com.medistock.medistock.dto.stockrequest;

import java.time.LocalDateTime;

public record StockRequestResponse(
        Long id, Long stockItemId, String medicineCode, String medicineName,
        Long supplierId, String supplierName, Integer requestedQuantity,
        Integer receivedQuantity, Integer pendingQuantity, String unit, String status,
        String notes, String requestedBy, String approvedBy, String orderedBy, String receivedBy,
        LocalDateTime requestedAt, LocalDateTime approvedAt, LocalDateTime orderedAt,
        LocalDateTime receivedAt, LocalDateTime updatedAt
) {}
