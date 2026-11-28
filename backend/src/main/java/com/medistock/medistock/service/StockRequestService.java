package com.medistock.medistock.service;

import com.medistock.medistock.dto.stockrequest.*;
import com.medistock.medistock.entity.*;
import com.medistock.medistock.exception.ResourceNotFoundException;
import com.medistock.medistock.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockRequestService {
    private final StockRequestRepository requestRepository;
    private final MedicineStockRepository stockRepository;
    private final InventoryRepository inventoryRepository;
    private final MedicineRepository medicineRepository;
    private final AlertService alertService;
    private final StockMovementService movementService;

    public StockRequestService(StockRequestRepository requestRepository, MedicineStockRepository stockRepository,
                               InventoryRepository inventoryRepository, MedicineRepository medicineRepository,
                               AlertService alertService, StockMovementService movementService) {
        this.requestRepository = requestRepository;
        this.stockRepository = stockRepository;
        this.inventoryRepository = inventoryRepository;
        this.medicineRepository = medicineRepository;
        this.alertService = alertService;
        this.movementService = movementService;
    }

    @Transactional(readOnly = true)
    public List<StockRequestResponse> getAll() {
        return requestRepository.findAllByOrderByRequestedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public StockRequestResponse create(StockRequestCreateRequest request, String username) {
        MedicineStock stock = stockRepository.findById(request.stockItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Stock item not found: " + request.stockItemId()));
        if (stock.getSupplierId() == null) throw new IllegalArgumentException("Assign a supplier before requesting stock");

        List<StockRequest.Status> active = List.of(StockRequest.Status.REQUESTED, StockRequest.Status.APPROVED,
                StockRequest.Status.ORDERED, StockRequest.Status.PARTIALLY_RECEIVED);
        if (requestRepository.existsByStockItemIdAndStatusIn(stock.getId(), active)) {
            throw new IllegalArgumentException("An active stock request already exists for " + stock.getMedicineName());
        }

        StockRequest entity = StockRequest.builder()
                .stockItemId(stock.getId()).medicineCode(stock.getMedicineCode()).medicineName(stock.getMedicineName())
                .supplierId(stock.getSupplierId()).supplierName(stock.getSupplierName())
                .requestedQuantity(request.requestedQuantity()).receivedQuantity(0).unit(stock.getUnit())
                .status(StockRequest.Status.REQUESTED).notes(clean(request.notes())).requestedBy(username).build();
        return toResponse(requestRepository.save(entity));
    }

    @Transactional
    public StockRequestResponse approve(Long id, String username) {
        StockRequest r = find(id);
        requireStatus(r, StockRequest.Status.REQUESTED);
        r.setStatus(StockRequest.Status.APPROVED); r.setApprovedBy(username); r.setApprovedAt(LocalDateTime.now());
        return toResponse(requestRepository.save(r));
    }

    @Transactional
    public StockRequestResponse order(Long id, String username) {
        StockRequest r = find(id);
        if (r.getStatus() != StockRequest.Status.REQUESTED && r.getStatus() != StockRequest.Status.APPROVED) {
            throw new IllegalArgumentException("Only requested or approved stock requests can be ordered");
        }
        if (r.getStatus() == StockRequest.Status.REQUESTED) {
            r.setApprovedBy(username); r.setApprovedAt(LocalDateTime.now());
        }
        r.setStatus(StockRequest.Status.ORDERED); r.setOrderedBy(username); r.setOrderedAt(LocalDateTime.now());
        return toResponse(requestRepository.save(r));
    }

    @Transactional
    public StockRequestResponse receive(Long id, StockReceiveRequest request, String username) {
        StockRequest r = find(id);
        if (r.getStatus() != StockRequest.Status.ORDERED && r.getStatus() != StockRequest.Status.PARTIALLY_RECEIVED) {
            throw new IllegalArgumentException("Only ordered stock requests can receive delivery");
        }
        int remaining = r.getRequestedQuantity() - r.getReceivedQuantity();
        if (request.receivedQuantity() > remaining) throw new IllegalArgumentException("Received quantity exceeds pending quantity " + remaining);

        MedicineStock stock = stockRepository.findById(r.getStockItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Stock item no longer exists: " + r.getStockItemId()));
        int before = stock.getQuantity();
        stock.setQuantity(before + request.receivedQuantity());
        stockRepository.save(stock);
        movementService.record(stock, StockMovement.Type.RECEIPT, before, stock.getQuantity(),
                "Supplier delivery received", "STOCK_REQUEST", r.getId(), username);

        medicineRepository.findByNameIgnoreCase(stock.getMedicineName()).ifPresent(medicine ->
                inventoryRepository.findByMedicineId(medicine.getId()).ifPresent(inv -> {
                    inv.setQuantity(inv.getQuantity() + request.receivedQuantity());
                    inventoryRepository.save(inv);
                })
        );

        int totalReceived = r.getReceivedQuantity() + request.receivedQuantity();
        r.setReceivedQuantity(totalReceived); r.setReceivedBy(username); r.setReceivedAt(LocalDateTime.now());
        r.setStatus(totalReceived >= r.getRequestedQuantity() ? StockRequest.Status.RECEIVED : StockRequest.Status.PARTIALLY_RECEIVED);
        StockRequest saved = requestRepository.save(r);
        alertService.detectLowStock(new com.medistock.medistock.dto.alert.LowStockDetectionRequest(List.of(
                new com.medistock.medistock.dto.alert.StockSnapshot(stock.getId(), stock.getMedicineName(), stock.getQuantity(), stock.getReorderLevel())
        )));
        return toResponse(saved);
    }

    @Transactional
    public StockRequestResponse cancel(Long id, String username) {
        StockRequest r = find(id);
        if (r.getStatus() == StockRequest.Status.RECEIVED || r.getStatus() == StockRequest.Status.CANCELLED)
            throw new IllegalArgumentException("This request can no longer be cancelled");
        r.setStatus(StockRequest.Status.CANCELLED);
        r.setNotes((r.getNotes() == null ? "" : r.getNotes() + " | ") + "Cancelled by " + username);
        return toResponse(requestRepository.save(r));
    }

    @Transactional
    public void delete(Long id) { requestRepository.delete(find(id)); }

    private StockRequest find(Long id) { return requestRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Stock request not found: " + id)); }
    private void requireStatus(StockRequest r, StockRequest.Status expected) { if (r.getStatus() != expected) throw new IllegalArgumentException("Expected status " + expected); }
    private String clean(String v) { return v == null || v.trim().isEmpty() ? null : v.trim(); }
    private StockRequestResponse toResponse(StockRequest r) {
        return new StockRequestResponse(r.getId(), r.getStockItemId(), r.getMedicineCode(), r.getMedicineName(),
                r.getSupplierId(), r.getSupplierName(), r.getRequestedQuantity(), r.getReceivedQuantity(),
                Math.max(0, r.getRequestedQuantity() - r.getReceivedQuantity()), r.getUnit(), r.getStatus().name(),
                r.getNotes(), r.getRequestedBy(), r.getApprovedBy(), r.getOrderedBy(), r.getReceivedBy(),
                r.getRequestedAt(), r.getApprovedAt(), r.getOrderedAt(), r.getReceivedAt(), r.getUpdatedAt());
    }
}
