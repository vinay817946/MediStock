package com.medistock.medistock.dto.billing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record BillingCreateRequest(
        @NotEmpty List<@NotNull @Valid BillingLineRequest> items,
        @Size(max = 120) String customerName,
        @Size(max = 24) String customerPhone,
        @NotBlank @Size(max = 20) String paymentMethod,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal discountPercent,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal taxPercent,
        @Size(max = 500) String notes
) {}
