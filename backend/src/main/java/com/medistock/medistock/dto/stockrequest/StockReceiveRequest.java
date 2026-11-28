package com.medistock.medistock.dto.stockrequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockReceiveRequest(@NotNull @Min(1) Integer receivedQuantity) {}
