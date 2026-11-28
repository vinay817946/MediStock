package com.medistock.medistock.repository;

import com.medistock.medistock.entity.StockRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockRequestRepository extends JpaRepository<StockRequest, Long> {
    List<StockRequest> findAllByOrderByRequestedAtDesc();
    boolean existsByStockItemIdAndStatusIn(Long stockItemId, List<StockRequest.Status> statuses);
    long countByStatusIn(List<StockRequest.Status> statuses);
}
