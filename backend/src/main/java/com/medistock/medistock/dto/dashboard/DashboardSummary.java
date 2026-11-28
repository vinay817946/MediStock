package com.medistock.medistock.dto.dashboard;

import java.math.BigDecimal;

public record DashboardSummary(
        long totalSuppliers,
        long activeSuppliers,
        long totalMedicineItems,
        long optimalStockItems,
        long lowStockItems,
        long outOfStockItems,
        long expiringSoonItems,
        long expiredItems,
        long totalUnits,
        BigDecimal inventoryValue,
        long pendingStockRequests,
        long openAlerts,
        long acknowledgedAlerts,
        long criticalActiveAlerts
) {}
