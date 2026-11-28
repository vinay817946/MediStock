package com.medistock.medistock.controller;

import com.medistock.medistock.dto.billing.BillingCreateRequest;
import com.medistock.medistock.dto.billing.BillingResponse;
import com.medistock.medistock.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/billing")
public class BillingController {
    private final BillingService billingService;

    public BillingController(BillingService billingService) { this.billingService = billingService; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public List<BillingResponse> getAll() { return billingService.getAll(); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public BillingResponse getById(@PathVariable Long id) { return billingService.getById(id); }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public ResponseEntity<BillingResponse> create(@Valid @RequestBody BillingCreateRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.create(request, auth.getName()));
    }
}
