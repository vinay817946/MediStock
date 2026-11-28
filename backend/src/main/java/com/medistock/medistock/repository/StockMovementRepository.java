package com.medistock.medistock.repository;

import com.medistock.medistock.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findTop500ByOrderByCreatedAtDesc();
    List<StockMovement> findByStockItemIdOrderByCreatedAtDesc(Long stockItemId);
}
