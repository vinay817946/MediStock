package com.medistock.medistock.dto.stock;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StockItemRequest(
        @NotBlank @Size(max=30) String medicineCode,
        @NotBlank @Size(max=180) String medicineName,
        @Size(max=100) String category,
        @Size(max=60) String batchNumber,
        Long supplierId,
        @Size(max=150) String supplierName,
        @NotNull @Min(0) Integer quantity,
        @NotNull @Min(0) Integer reorderLevel,
        @NotBlank @Size(max=30) String unit,
        LocalDate manufacturingDate,
        LocalDate expiryDate,
        @DecimalMin("0.00") BigDecimal unitPrice
) {}
