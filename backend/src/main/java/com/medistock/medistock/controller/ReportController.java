package com.medistock.medistock.controller;

import com.medistock.medistock.service.ReportService;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService service;
    public ReportController(ReportService service) { this.service = service; }

    @GetMapping("/inventory.csv")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public ResponseEntity<byte[]> csv() { return file(service.inventoryCsv(), "medistock-inventory.csv", "text/csv"); }
    @GetMapping("/inventory.xlsx")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public ResponseEntity<byte[]> xlsx() { return file(service.inventoryXlsx(), "medistock-inventory.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"); }
    @GetMapping("/inventory.pdf")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public ResponseEntity<byte[]> pdf() { return file(service.inventoryPdf(), "medistock-inventory.pdf", "application/pdf"); }
    @GetMapping("/movements.csv")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public ResponseEntity<byte[]> movements() { return file(service.movementsCsv(), "medistock-stock-movements.csv", "text/csv"); }
    @GetMapping("/purchases.csv")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public ResponseEntity<byte[]> purchases() { return file(service.purchasesCsv(), "medistock-purchase-history.csv", "text/csv"); }

    private ResponseEntity<byte[]> file(byte[] bytes, String name, String type) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentLength(bytes.length).body(bytes);
    }
}
