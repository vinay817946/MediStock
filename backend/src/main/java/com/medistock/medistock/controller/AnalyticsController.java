package com.medistock.medistock.controller;

import com.medistock.medistock.dto.dashboard.AnalyticsResponse;
import com.medistock.medistock.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService service;
    public AnalyticsController(AnalyticsService service) { this.service = service; }
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST','STAFF')")
    public AnalyticsResponse analytics() { return service.analytics(); }
}
