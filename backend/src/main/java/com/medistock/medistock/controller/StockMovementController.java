package com.medistock.medistock.controller;

import com.medistock.medistock.dto.stock.StockMovementResponse;
import com.medistock.medistock.service.StockMovementService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {
    private final StockMovementService service;
    public StockMovementController(StockMovementService service) { this.service = service; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public List<StockMovementResponse> getAll(@RequestParam(required = false) Long stockItemId) {
        return service.getAll(stockItemId);
    }
}
