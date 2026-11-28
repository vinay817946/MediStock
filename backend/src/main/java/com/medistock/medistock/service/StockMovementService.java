package com.medistock.medistock.service;

import com.medistock.medistock.dto.stock.StockMovementResponse;
import com.medistock.medistock.entity.MedicineStock;
import com.medistock.medistock.entity.StockMovement;
import com.medistock.medistock.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class StockMovementService {
    private final StockMovementRepository repository;
    public StockMovementService(StockMovementRepository repository) { this.repository = repository; }

    @Transactional
    public void record(MedicineStock item, StockMovement.Type type, int before, int after,
                       String reason, String referenceType, Long referenceId, String username) {
        if (before == after) return;
        repository.save(StockMovement.builder().stockItemId(item.getId()).medicineCode(item.getMedicineCode())
                .medicineName(item.getMedicineName()).type(type).quantityBefore(before)
                .quantityChange(after - before).quantityAfter(after).reason(reason)
                .referenceType(referenceType).referenceId(referenceId).performedBy(username).build());
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getAll(Long stockItemId) {
        List<StockMovement> rows = stockItemId == null ? repository.findTop500ByOrderByCreatedAtDesc()
                : repository.findByStockItemIdOrderByCreatedAtDesc(stockItemId);
        return rows.stream().map(this::response).toList();
    }

    private StockMovementResponse response(StockMovement m) {
        return new StockMovementResponse(m.getId(), m.getStockItemId(), m.getMedicineCode(), m.getMedicineName(),
                m.getType().name(), m.getQuantityBefore(), m.getQuantityChange(), m.getQuantityAfter(),
                m.getReason(), m.getReferenceType(), m.getReferenceId(), m.getPerformedBy(), m.getCreatedAt());
    }
}
