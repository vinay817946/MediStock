package com.medistock.medistock.service;

import com.medistock.medistock.dto.alert.LowStockDetectionRequest;
import com.medistock.medistock.dto.alert.StockSnapshot;
import com.medistock.medistock.dto.stock.StockItemResponse;
import com.medistock.medistock.dto.stock.StockItemRequest;
import com.medistock.medistock.entity.MedicineStock;
import com.medistock.medistock.entity.StockMovement;
import com.medistock.medistock.entity.StockRequest;
import com.medistock.medistock.exception.ResourceNotFoundException;
import com.medistock.medistock.repository.MedicineStockRepository;
import com.medistock.medistock.repository.StockRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class StockService {

    private final MedicineStockRepository stockRepository;
    private final AlertService alertService;
    private final StockMovementService movementService;
    private final StockRequestRepository requestRepository;

    public StockService(MedicineStockRepository stockRepository, AlertService alertService,
                        StockMovementService movementService, StockRequestRepository requestRepository) {
        this.stockRepository = stockRepository;
        this.alertService = alertService;
        this.movementService = movementService;
        this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public List<StockItemResponse> getAll() {
        return stockRepository.findAllByOrderByMedicineNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public StockItemResponse create(StockItemRequest request, String username) {
        if (stockRepository.existsByMedicineCodeIgnoreCase(request.medicineCode().trim()))
            throw new IllegalArgumentException("Medicine code already exists");
        validateDates(request);
        MedicineStock item = new MedicineStock(); apply(request, item);
        MedicineStock saved = stockRepository.save(item);
        movementService.record(saved, StockMovement.Type.RECEIPT, 0, saved.getQuantity(),
                "Opening stock batch created", "STOCK", saved.getId(), username);
        refresh(saved); return toResponse(saved);
    }

    @Transactional
    public StockItemResponse update(Long id, StockItemRequest request, String username) {
        MedicineStock item = stockRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Stock item not found: " + id));
        stockRepository.findByMedicineCodeIgnoreCase(request.medicineCode().trim())
                .filter(other -> !other.getId().equals(id)).ifPresent(other -> { throw new IllegalArgumentException("Medicine code already exists"); });
        validateDates(request); int before = item.getQuantity(); apply(request, item); MedicineStock saved = stockRepository.save(item);
        movementService.record(saved, StockMovement.Type.ADJUSTMENT, before, saved.getQuantity(),
                "Stock batch record updated", "STOCK", saved.getId(), username);
        refresh(saved); return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        MedicineStock item = stockRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Stock item not found: " + id));
        if (requestRepository.existsByStockItemIdAndStatusIn(id, List.of(StockRequest.Status.REQUESTED,
                StockRequest.Status.APPROVED, StockRequest.Status.ORDERED, StockRequest.Status.PARTIALLY_RECEIVED)))
            throw new IllegalArgumentException("Cancel or complete active stock requests before deleting this batch");
        alertService.resolveForDeletedStock(id); stockRepository.delete(item);
    }

    @Transactional
    public StockItemResponse updateQuantity(Long id, int quantity, String username) {
        MedicineStock item = stockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock item not found: " + id));
        int before = item.getQuantity();
        item.setQuantity(quantity);
        MedicineStock saved = stockRepository.save(item);
        movementService.record(saved, StockMovement.Type.ADJUSTMENT, before, quantity,
                "Manual stock reconciliation", "STOCK", saved.getId(), username);

        alertService.detectLowStock(new LowStockDetectionRequest(List.of(
                new StockSnapshot(saved.getId(), saved.getMedicineName(), saved.getQuantity(), saved.getReorderLevel())
        )));

        return toResponse(saved);
    }

    private void refresh(MedicineStock item) {
        alertService.detectLowStock(new LowStockDetectionRequest(List.of(new StockSnapshot(item.getId(), item.getMedicineName(), item.getQuantity(), item.getReorderLevel()))));
        alertService.detectExpiry(List.of(item));
    }

    private void validateDates(StockItemRequest r) {
        if (r.manufacturingDate() != null && r.expiryDate() != null && r.manufacturingDate().isAfter(r.expiryDate()))
            throw new IllegalArgumentException("Manufacturing date must be before expiry date");
    }

    private void apply(StockItemRequest r, MedicineStock item) {
        item.setMedicineCode(r.medicineCode().trim().toUpperCase()); item.setMedicineName(r.medicineName().trim());
        item.setCategory(clean(r.category())); item.setBatchNumber(clean(r.batchNumber())); item.setSupplierId(r.supplierId());
        item.setSupplierName(clean(r.supplierName())); item.setQuantity(r.quantity()); item.setReorderLevel(r.reorderLevel());
        item.setUnit(r.unit().trim()); item.setManufacturingDate(r.manufacturingDate()); item.setExpiryDate(r.expiryDate()); item.setUnitPrice(r.unitPrice());
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    @Transactional
    public void refreshAllAlerts() {
        List<StockSnapshot> snapshots = stockRepository.findAllByOrderByMedicineNameAsc().stream()
                .map(item -> new StockSnapshot(item.getId(), item.getMedicineName(), item.getQuantity(), item.getReorderLevel()))
                .toList();
        if (!snapshots.isEmpty()) {
            alertService.detectLowStock(new LowStockDetectionRequest(snapshots));
            alertService.detectExpiry(stockRepository.findAllByOrderByMedicineNameAsc());
        }
    }

    public String statusFor(MedicineStock item) {
        if (item.getQuantity() <= 0) return "OUT_OF_STOCK";
        if (item.getQuantity() <= item.getReorderLevel()) return "LOW_STOCK";
        return "OPTIMAL";
    }

    private StockItemResponse toResponse(MedicineStock item) {
        Long days = item.getExpiryDate() == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), item.getExpiryDate());
        String expiryStatus = days == null ? "UNKNOWN" : days < 0 ? "EXPIRED" : days <= 30 ? "CRITICAL"
                : days <= 90 ? "NEAR_EXPIRY" : "SAFE";
        return new StockItemResponse(
                item.getId(), item.getMedicineCode(), item.getMedicineName(), item.getCategory(),
                item.getBatchNumber(), item.getSupplierId(), item.getSupplierName(), item.getQuantity(),
                item.getReorderLevel(), item.getUnit(), item.getManufacturingDate(), item.getExpiryDate(),
                days, expiryStatus, item.getUnitPrice(),
                statusFor(item), item.getUpdatedAt()
        );
    }
}
