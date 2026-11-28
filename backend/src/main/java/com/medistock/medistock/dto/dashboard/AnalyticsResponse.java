package com.medistock.medistock.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsResponse(List<NamedValue> stockByCategory, List<NamedValue> stockStatus,
                                List<NamedValue> expiryStatus, List<SupplierMetric> suppliers,
                                BigDecimal inventoryValue, long totalUnits) {
    public record NamedValue(String name, long value) {}
    public record SupplierMetric(Long id, String name, long medicineCount, long units,
                                 BigDecimal inventoryValue, BigDecimal rating, Integer leadTimeDays) {}
}
