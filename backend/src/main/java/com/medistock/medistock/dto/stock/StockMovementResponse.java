package com.medistock.medistock.dto.stock;

import java.time.LocalDateTime;

public record StockMovementResponse(Long id, Long stockItemId, String medicineCode, String medicineName,
                                    String type, Integer quantityBefore, Integer quantityChange,
                                    Integer quantityAfter, String reason, String referenceType,
                                    Long referenceId, String performedBy, LocalDateTime createdAt) {}
