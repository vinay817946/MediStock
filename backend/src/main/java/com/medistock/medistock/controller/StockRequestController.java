package com.medistock.medistock.controller;

import com.medistock.medistock.dto.stockrequest.*;
import com.medistock.medistock.service.StockRequestService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/stock-requests")
public class StockRequestController {
    private final StockRequestService service;
    public StockRequestController(StockRequestService service) { this.service = service; }

    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public List<StockRequestResponse> getAll() { return service.getAll(); }

    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public ResponseEntity<StockRequestResponse> create(@Valid @RequestBody StockRequestCreateRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, auth.getName()));
    }

    @PatchMapping("/{id}/approve") @PreAuthorize("hasRole('ADMIN')")
    public StockRequestResponse approve(@PathVariable Long id, Authentication auth) { return service.approve(id, auth.getName()); }

    @PatchMapping("/{id}/order") @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public StockRequestResponse order(@PathVariable Long id, Authentication auth) { return service.order(id, auth.getName()); }

    @PatchMapping("/{id}/receive") @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public StockRequestResponse receive(@PathVariable Long id, @Valid @RequestBody StockReceiveRequest request, Authentication auth) {
        return service.receive(id, request, auth.getName());
    }

    @PatchMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')")
    public StockRequestResponse cancel(@PathVariable Long id, Authentication auth) { return service.cancel(id, auth.getName()); }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
