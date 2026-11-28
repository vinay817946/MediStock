package com.medistock.medistock.service;

import com.medistock.medistock.dto.dashboard.AnalyticsResponse;
import com.medistock.medistock.entity.MedicineStock;
import com.medistock.medistock.entity.Supplier;
import com.medistock.medistock.repository.MedicineStockRepository;
import com.medistock.medistock.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AnalyticsService {
    private final MedicineStockRepository stockRepository;
    private final SupplierRepository supplierRepository;
    public AnalyticsService(MedicineStockRepository stockRepository, SupplierRepository supplierRepository) {
        this.stockRepository = stockRepository; this.supplierRepository = supplierRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse analytics() {
        List<MedicineStock> stock = stockRepository.findAllByOrderByMedicineNameAsc();
        Map<String, Long> categories = new TreeMap<>();
        Map<String, Long> statuses = new LinkedHashMap<>();
        Map<String, Long> expiry = new LinkedHashMap<>();
        statuses.put("OPTIMAL", 0L); statuses.put("LOW_STOCK", 0L); statuses.put("OUT_OF_STOCK", 0L);
        expiry.put("SAFE", 0L); expiry.put("NEAR_EXPIRY", 0L); expiry.put("CRITICAL", 0L); expiry.put("EXPIRED", 0L); expiry.put("UNKNOWN", 0L);
        BigDecimal totalValue = BigDecimal.ZERO; long totalUnits = 0;
        LocalDate today = LocalDate.now();
        for (MedicineStock s : stock) {
            long qty = Math.max(0, s.getQuantity()); totalUnits += qty;
            categories.merge(s.getCategory() == null ? "Uncategorized" : s.getCategory(), qty, Long::sum);
            String status = s.getQuantity() <= 0 ? "OUT_OF_STOCK" : s.getQuantity() <= s.getReorderLevel() ? "LOW_STOCK" : "OPTIMAL";
            statuses.merge(status, 1L, Long::sum);
            String exp = "UNKNOWN";
            if (s.getExpiryDate() != null) {
                long days = ChronoUnit.DAYS.between(today, s.getExpiryDate());
                exp = days < 0 ? "EXPIRED" : days <= 30 ? "CRITICAL" : days <= 90 ? "NEAR_EXPIRY" : "SAFE";
            }
            expiry.merge(exp, 1L, Long::sum);
            if (s.getUnitPrice() != null) totalValue = totalValue.add(s.getUnitPrice().multiply(BigDecimal.valueOf(qty)));
        }
        List<Supplier> suppliers = supplierRepository.findAllByOrderByNameAsc();
        List<AnalyticsResponse.SupplierMetric> supplierMetrics = suppliers.stream().map(s -> {
            List<MedicineStock> supplied = stock.stream().filter(i -> Objects.equals(i.getSupplierId(), s.getId())).toList();
            long units = supplied.stream().mapToLong(i -> Math.max(0, i.getQuantity())).sum();
            BigDecimal value = supplied.stream().map(i -> i.getUnitPrice() == null ? BigDecimal.ZERO
                    : i.getUnitPrice().multiply(BigDecimal.valueOf(Math.max(0, i.getQuantity()))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new AnalyticsResponse.SupplierMetric(s.getId(), s.getName(), supplied.size(), units, value, s.getRating(), s.getLeadTimeDays());
        }).toList();
        return new AnalyticsResponse(values(categories), values(statuses), values(expiry), supplierMetrics, totalValue, totalUnits);
    }

    private List<AnalyticsResponse.NamedValue> values(Map<String, Long> map) {
        return map.entrySet().stream().map(e -> new AnalyticsResponse.NamedValue(e.getKey(), e.getValue())).toList();
    }
}
