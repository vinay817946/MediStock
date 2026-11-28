package com.medistock.medistock.dto.billing;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BillingLineRequest(
        @NotNull Long stockItemId,
        @NotNull @Min(1) Integer quantity
) {}
