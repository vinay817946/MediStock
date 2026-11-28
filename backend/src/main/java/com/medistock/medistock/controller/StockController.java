package com.medistock.medistock.controller;

import com.medistock.medistock.dto.stock.StockItemResponse;
import com.medistock.medistock.dto.stock.StockQuantityUpdateRequest;
import com.medistock.medistock.dto.stock.StockItemRequest;
import com.medistock.medistock.service.StockService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public List<StockItemResponse> getAll() {
        return stockService.getAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public StockItemResponse create(@Valid @RequestBody StockItemRequest request, Authentication authentication) {
        return stockService.create(request, authentication.getName());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public StockItemResponse update(@PathVariable Long id, @Valid @RequestBody StockItemRequest request, Authentication authentication) {
        return stockService.update(id, request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { stockService.delete(id); }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public StockItemResponse updateQuantity(
            @PathVariable Long id,
            @Valid @RequestBody StockQuantityUpdateRequest request,
            Authentication authentication
    ) {
        return stockService.updateQuantity(id, request.quantity(), authentication.getName());
    }

    @PostMapping("/refresh-alerts")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public void refreshAlerts() {
        stockService.refreshAllAlerts();
    }
}
