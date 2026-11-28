package com.medistock.medistock.service;

import com.medistock.medistock.dto.alert.LowStockDetectionRequest;
import com.medistock.medistock.dto.alert.StockSnapshot;
import com.medistock.medistock.dto.billing.*;
import com.medistock.medistock.entity.*;
import com.medistock.medistock.exception.ResourceNotFoundException;
import com.medistock.medistock.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BillingService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final Set<String> PAYMENT_METHODS = Set.of("CASH", "UPI", "CARD", "OTHER");

    private final SalesBillRepository billRepository;
    private final MedicineStockRepository stockRepository;
    private final MedicineRepository medicineRepository;
    private final InventoryRepository inventoryRepository;
    private final StockMovementService movementService;
    private final AlertService alertService;

    public BillingService(SalesBillRepository billRepository,
                          MedicineStockRepository stockRepository,
                          MedicineRepository medicineRepository,
                          InventoryRepository inventoryRepository,
                          StockMovementService movementService,
                          AlertService alertService) {
        this.billRepository = billRepository;
        this.stockRepository = stockRepository;
        this.medicineRepository = medicineRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementService = movementService;
        this.alertService = alertService;
    }

    @Transactional(readOnly = true)
    public List<BillingResponse> getAll() {
        return billRepository.findTop100ByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BillingResponse getById(Long id) {
        return toResponse(billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id)));
    }

    @Transactional
    public BillingResponse create(BillingCreateRequest request, String username) {
        String paymentMethod = request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!PAYMENT_METHODS.contains(paymentMethod)) {
            throw new IllegalArgumentException("Payment method must be CASH, UPI, CARD or OTHER");
        }
        BigDecimal discountPercent = percentage(request.discountPercent(), "Discount");
        BigDecimal taxPercent = percentage(request.taxPercent(), "Tax");

        Set<Long> ids = new HashSet<>();
        for (BillingLineRequest line : request.items()) {
            if (!ids.add(line.stockItemId())) {
                throw new IllegalArgumentException("A medicine batch can appear only once in a bill. Update its quantity instead.");
            }
        }

        // Lock rows in ID order so simultaneous billing requests cannot oversell the same stock.
        List<Long> sortedIds = ids.stream().sorted().toList();
        Map<Long, MedicineStock> lockedStock = new HashMap<>();
        for (Long id : sortedIds) {
            MedicineStock stock = stockRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Stock item not found: " + id));
            lockedStock.put(id, stock);
        }

        for (BillingLineRequest line : request.items()) {
            MedicineStock stock = lockedStock.get(line.stockItemId());
            if (line.quantity() <= 0) throw new IllegalArgumentException("Quantity must be greater than zero");
            if (stock.getQuantity() < line.quantity()) {
                throw new IllegalArgumentException("Insufficient stock for " + stock.getMedicineName()
                        + ". Available: " + stock.getQuantity() + ", requested: " + line.quantity());
            }
            if (stock.getExpiryDate() != null && stock.getExpiryDate().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("Cannot bill expired batch " + stock.getBatchNumber()
                        + " of " + stock.getMedicineName());
            }
        }

        // Catalogue price is the selling price. Batch unitPrice remains the inventory valuation price.
        List<PreparedLine> prepared = new ArrayList<>();
        BigDecimal subtotal = ZERO;
        BigDecimal discountAmount = ZERO;
        BigDecimal taxAmount = ZERO;
        BigDecimal grandTotal = ZERO;

        for (BillingLineRequest line : request.items()) {
            MedicineStock stock = lockedStock.get(line.stockItemId());
            BigDecimal unitPrice = medicineRepository.findByNameIgnoreCase(stock.getMedicineName())
                    .map(Medicine::getPrice)
                    .orElse(stock.getUnitPrice());
            if (unitPrice == null || unitPrice.signum() <= 0) {
                throw new IllegalArgumentException("Set a selling price greater than zero in the medicine catalogue for " + stock.getMedicineName());
            }

            BigDecimal lineSubtotal = money(unitPrice.multiply(BigDecimal.valueOf(line.quantity())));
            BigDecimal lineDiscount = percentAmount(lineSubtotal, discountPercent);
            BigDecimal taxable = money(lineSubtotal.subtract(lineDiscount));
            BigDecimal lineTax = percentAmount(taxable, taxPercent);
            BigDecimal lineTotal = money(taxable.add(lineTax));
            prepared.add(new PreparedLine(stock, line.quantity(), unitPrice, lineSubtotal, lineDiscount, lineTax, lineTotal));
            subtotal = subtotal.add(lineSubtotal);
            discountAmount = discountAmount.add(lineDiscount);
            taxAmount = taxAmount.add(lineTax);
            grandTotal = grandTotal.add(lineTotal);
        }

        subtotal = money(subtotal);
        discountAmount = money(discountAmount);
        BigDecimal taxableAmount = money(subtotal.subtract(discountAmount));
        taxAmount = money(taxAmount);
        grandTotal = money(grandTotal);

        SalesBill bill = SalesBill.builder()
                .billNumber("P-" + UUID.randomUUID().toString().replace("-", ""))
                .customerName(clean(request.customerName()))
                .customerPhone(clean(request.customerPhone()))
                .paymentMethod(paymentMethod)
                .subtotal(subtotal)
                .discountPercent(discountPercent)
                .discountAmount(discountAmount)
                .taxableAmount(taxableAmount)
                .taxPercent(taxPercent)
                .taxAmount(taxAmount)
                .grandTotal(grandTotal)
                .notes(clean(request.notes()))
                .billedBy(username)
                .build();
        billRepository.saveAndFlush(bill);
        String billNumber = "MS-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + String.format(Locale.ROOT, "%06d", bill.getId());
        bill.setBillNumber(billNumber);

        List<StockSnapshot> snapshots = new ArrayList<>();
        Set<String> changedMedicineNames = new LinkedHashSet<>();
        for (PreparedLine line : prepared) {
            MedicineStock stock = line.stock();
            int before = stock.getQuantity();
            stock.setQuantity(before - line.quantity());
            MedicineStock savedStock = stockRepository.save(stock);
            movementService.record(savedStock, StockMovement.Type.ISSUE, before, savedStock.getQuantity(),
                    "Customer sale " + billNumber, "SALES_BILL", bill.getId(), username);

            bill.addItem(SalesBillItem.builder()
                    .stockItemId(stock.getId())
                    .medicineCode(stock.getMedicineCode())
                    .medicineName(stock.getMedicineName())
                    .batchNumber(stock.getBatchNumber())
                    .unit(stock.getUnit())
                    .quantity(line.quantity())
                    .unitPrice(line.unitPrice())
                    .lineSubtotal(line.lineSubtotal())
                    .discountAmount(line.discountAmount())
                    .taxAmount(line.taxAmount())
                    .lineTotal(line.lineTotal())
                    .build());

            snapshots.add(new StockSnapshot(savedStock.getId(), savedStock.getMedicineName(),
                    savedStock.getQuantity(), savedStock.getReorderLevel()));
            changedMedicineNames.add(stock.getMedicineName());
        }

        // Inventory is the medicine-level total; synchronize it with all remaining batch rows.
        for (String medicineName : changedMedicineNames) {
            medicineRepository.findByNameIgnoreCase(medicineName).ifPresent(medicine ->
                    inventoryRepository.findByMedicineId(medicine.getId()).ifPresent(inventory -> {
                        int totalAcrossBatches = stockRepository.findAllByMedicineNameIgnoreCase(medicineName)
                                .stream().mapToInt(s -> Math.max(0, s.getQuantity())).sum();
                        inventory.setQuantity(totalAcrossBatches);
                        inventoryRepository.save(inventory);
                    })
            );
        }

        billRepository.saveAndFlush(bill);
        if (!snapshots.isEmpty()) alertService.detectLowStock(new LowStockDetectionRequest(snapshots));
        return toResponse(bill);
    }

    private BigDecimal percentage(BigDecimal value, String label) {
        BigDecimal result = value == null ? ZERO : value;
        if (result.compareTo(BigDecimal.ZERO) < 0 || result.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException(label + " percentage must be between 0 and 100");
        }
        return result.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentAmount(BigDecimal amount, BigDecimal percent) {
        return money(amount.multiply(percent).divide(HUNDRED, 4, RoundingMode.HALF_UP));
    }

    private BigDecimal money(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private BillingResponse toResponse(SalesBill bill) {
        List<BillingItemResponse> items = bill.getItems().stream().map(item -> new BillingItemResponse(
                item.getId(), item.getStockItemId(), item.getMedicineCode(), item.getMedicineName(),
                item.getBatchNumber(), item.getUnit(), item.getQuantity(), item.getUnitPrice(),
                item.getLineSubtotal(), item.getDiscountAmount(), item.getTaxAmount(), item.getLineTotal()
        )).toList();
        return new BillingResponse(bill.getId(), bill.getBillNumber(), bill.getCustomerName(), bill.getCustomerPhone(),
                bill.getPaymentMethod(), bill.getSubtotal(), bill.getDiscountPercent(), bill.getDiscountAmount(),
                bill.getTaxableAmount(), bill.getTaxPercent(), bill.getTaxAmount(), bill.getGrandTotal(),
                bill.getNotes(), bill.getBilledBy(), bill.getCreatedAt(), items);
    }

    private record PreparedLine(MedicineStock stock, int quantity, BigDecimal unitPrice,
                                 BigDecimal lineSubtotal, BigDecimal discountAmount,
                                 BigDecimal taxAmount, BigDecimal lineTotal) {}
}
