package com.medistock.medistock.repository;

import com.medistock.medistock.entity.SalesBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface SalesBillRepository extends JpaRepository<SalesBill, Long> {
    @EntityGraph(attributePaths = "items")
    List<SalesBill> findTop100ByOrderByCreatedAtDesc();

    @Override
    @EntityGraph(attributePaths = "items")
    java.util.Optional<SalesBill> findById(Long id);
}
