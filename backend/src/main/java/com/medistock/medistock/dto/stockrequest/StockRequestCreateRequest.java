package com.medistock.medistock.dto.stockrequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockRequestCreateRequest(
        @NotNull Long stockItemId,
        @NotNull @Min(1) Integer requestedQuantity,
        String notes
) {}
