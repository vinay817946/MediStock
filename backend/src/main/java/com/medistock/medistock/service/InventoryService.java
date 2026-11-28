package com.medistock.medistock.service;

import com.medistock.medistock.dto.InventoryRequest;
import com.medistock.medistock.dto.InventoryResponse;
import com.medistock.medistock.entity.Inventory;
import com.medistock.medistock.entity.Medicine;
import com.medistock.medistock.entity.MedicineStock;
import com.medistock.medistock.entity.StockMovement;
import com.medistock.medistock.repository.InventoryRepository;
import com.medistock.medistock.repository.MedicineRepository;
import com.medistock.medistock.repository.MedicineStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {
    private final InventoryRepository inventoryRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineStockRepository stockRepository;
    private final AlertService alertService;
    private final StockMovementService movementService;

    public InventoryService(InventoryRepository inventoryRepository, MedicineRepository medicineRepository,
                            MedicineStockRepository stockRepository, AlertService alertService,
                            StockMovementService movementService) {
        this.inventoryRepository = inventoryRepository;
        this.medicineRepository = medicineRepository;
        this.stockRepository = stockRepository;
        this.alertService = alertService;
        this.movementService = movementService;
    }

    @Transactional
    public InventoryResponse createInventory(InventoryRequest request, String username) {
        Medicine medicine = medicineRepository.findById(request.getMedicineId()).orElseThrow(() -> new RuntimeException("Medicine not found"));
        if (inventoryRepository.findByMedicineId(request.getMedicineId()).isPresent()) throw new RuntimeException("Inventory already exists for this medicine");
        Inventory saved = inventoryRepository.save(Inventory.builder().medicine(medicine).quantity(request.getQuantity()).reorderLevel(medicine.getReorderLevel()).build());
        syncOperationalStock(saved, username);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true) public List<InventoryResponse> getAllInventory() { return inventoryRepository.findAll().stream().map(this::mapToResponse).toList(); }
    @Transactional(readOnly = true) public InventoryResponse getInventoryById(Long id) { return mapToResponse(inventoryRepository.findById(id).orElseThrow(() -> new RuntimeException("Inventory not found"))); }
    @Transactional(readOnly = true) public InventoryResponse getInventoryByMedicine(Long medicineId) { return mapToResponse(inventoryRepository.findByMedicineId(medicineId).orElseThrow(() -> new RuntimeException("Inventory not found"))); }

    @Transactional
    public InventoryResponse updateStock(Long id, Integer quantity, String username) {
        Inventory inventory = inventoryRepository.findById(id).orElseThrow(() -> new RuntimeException("Inventory not found"));
        if (quantity < 0) throw new RuntimeException("Quantity cannot be negative");
        inventory.setQuantity(quantity);
        Inventory saved = inventoryRepository.save(inventory);
        syncOperationalStock(saved, username);
        return mapToResponse(saved);
    }

    private void syncOperationalStock(Inventory inventory, String username) {
        stockRepository.findByMedicineNameIgnoreCase(inventory.getMedicine().getName()).ifPresent(stock -> {
            int before = stock.getQuantity();
            stock.setQuantity(inventory.getQuantity());
            stock.setReorderLevel(inventory.getReorderLevel());
            MedicineStock savedStock = stockRepository.save(stock);
            movementService.record(savedStock, StockMovement.Type.ADJUSTMENT, before, savedStock.getQuantity(),
                    "Inventory control adjustment", "INVENTORY", inventory.getId(), username);
            alertService.detectLowStock(new com.medistock.medistock.dto.alert.LowStockDetectionRequest(List.of(
                    new com.medistock.medistock.dto.alert.StockSnapshot(savedStock.getId(), savedStock.getMedicineName(), savedStock.getQuantity(), savedStock.getReorderLevel())
            )));
        });
    }

    private InventoryResponse mapToResponse(Inventory inventory) {
        String status = inventory.getQuantity() == 0 ? "OUT_OF_STOCK" : inventory.getQuantity() <= inventory.getReorderLevel() ? "LOW_STOCK" : "IN_STOCK";
        return InventoryResponse.builder().id(inventory.getId()).medicineId(inventory.getMedicine().getId())
                .medicineName(inventory.getMedicine().getName()).quantity(inventory.getQuantity())
                .reorderLevel(inventory.getReorderLevel()).status(status).build();
    }
}
