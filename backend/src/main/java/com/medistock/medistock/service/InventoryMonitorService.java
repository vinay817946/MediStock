package com.medistock.medistock.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class InventoryMonitorService {
    private final StockService stockService;
    public InventoryMonitorService(StockService stockService) { this.stockService = stockService; }

    @Scheduled(cron = "${medistock.monitor.cron:0 0 6 * * *}")
    public void runDailyInventoryChecks() {
        stockService.refreshAllAlerts();
    }
}
