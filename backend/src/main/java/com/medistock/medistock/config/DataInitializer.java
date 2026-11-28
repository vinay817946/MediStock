package com.medistock.medistock.config;

import com.medistock.medistock.entity.*;
import com.medistock.medistock.repository.*;
import com.medistock.medistock.service.StockService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Configuration
public class DataInitializer {

    record Seed(String code, String name, String category, String manufacturer, String batch,
                int supplierIndex, int quantity, int reorder, String unit, int expiryMonths, String price) {}

    @Bean
    CommandLineRunner initializeProjectData(RoleRepository roleRepository, SupplierRepository supplierRepository,
            MedicineStockRepository stockRepository, MedicineRepository medicineRepository,
            InventoryRepository inventoryRepository, StockRequestRepository stockRequestRepository, StockService stockService) {
        return args -> {
            createRole(roleRepository, "ADMIN"); createRole(roleRepository, "PHARMACIST"); createRole(roleRepository, "STAFF");
            seedSuppliers(supplierRepository);
            List<Seed> seeds = sampleMedicines();
            seedMedicineStock(stockRepository, supplierRepository, seeds);
            seedMedicineMasterAndInventory(medicineRepository, inventoryRepository, seeds);
            seedStockRequests(stockRequestRepository, stockRepository);
            stockService.refreshAllAlerts();
        };
    }

    private void createRole(RoleRepository repository, String roleName) {
        if (repository.findByName(roleName).isEmpty()) repository.save(new Role(roleName));
    }

    private void seedSuppliers(SupplierRepository repository) {
        if (repository.count() > 0) return;
        repository.saveAll(List.of(
            supplier("Apollo Pharma Distributors", "Ramesh Kumar", "orders@apollopharmadist.in", "9876543210", "Vijayawada", "Andhra Pradesh", "GST-AP-001", "DL-AP-101", "4.80", 2),
            supplier("MedPlus Wholesale Network", "S. Priya", "supply@medpluswholesale.in", "9123456780", "Hyderabad", "Telangana", "GST-TS-002", "DL-TS-204", "4.60", 3),
            supplier("CureLine Medical Supplies", "Arjun Reddy", "sales@cureline.in", "9012345678", "Guntur", "Andhra Pradesh", "GST-AP-003", "DL-AP-309", "4.40", 4),
            supplier("HealthBridge Lifesciences", "Neha Sharma", "dispatch@healthbridge.in", "9988776655", "Chennai", "Tamil Nadu", "GST-TN-004", "DL-TN-411", "4.70", 2),
            supplier("VedaCare Pharma Supply", "Kiran Rao", "orders@vedacare.in", "9345678901", "Kurnool", "Andhra Pradesh", "GST-AP-005", "DL-AP-512", "4.50", 3)
        ));
    }

    private Supplier supplier(String name, String contact, String email, String phone, String city, String state,
                              String gst, String license, String rating, int leadTime) {
        return Supplier.builder().name(name).contactPerson(contact).email(email).phone(phone).city(city).state(state)
                .gstNumber(gst).licenseNumber(license).status(Supplier.Status.ACTIVE).rating(new BigDecimal(rating)).leadTimeDays(leadTime).build();
    }

    private List<Seed> sampleMedicines() {
        return List.of(
            new Seed("MED-001","Paracetamol 500mg","Analgesic","Cipla","PCM-2608-A",0,120,30,"tablets",18,"1.20"),
            new Seed("MED-002","Amoxicillin 500mg","Antibiotic","Sun Pharma","AMX-2607-B",1,12,25,"capsules",12,"6.50"),
            new Seed("MED-003","Ibuprofen 400mg","Analgesic","Abbott","IBU-2606-C",2,0,20,"tablets",16,"2.40"),
            new Seed("MED-004","Cetirizine 10mg","Antihistamine","Dr Reddy's","CTZ-2608-D",0,18,15,"tablets",20,"1.80"),
            new Seed("MED-005","Metformin 500mg","Antidiabetic","USV","MET-2605-E",3,8,20,"tablets",14,"2.10"),
            new Seed("MED-006","Azithromycin 500mg","Antibiotic","Alembic","AZM-2607-F",1,30,10,"tablets",11,"18.00"),
            new Seed("MED-007","ORS Sachet","Rehydration","FDC","ORS-2609-G",2,5,25,"sachets",24,"12.00"),
            new Seed("MED-008","Pantoprazole 40mg","Gastrointestinal","Alkem","PAN-2608-H",0,40,15,"tablets",19,"4.50"),
            new Seed("MED-009","Human Insulin 40 IU/ml","Antidiabetic","Biocon","INS-2608-I",3,6,12,"vials",8,"165.00"),
            new Seed("MED-010","Atorvastatin 10mg","Cardiovascular","Zydus","ATV-2607-J",1,55,20,"tablets",17,"5.30"),
            new Seed("MED-011","Amlodipine 5mg","Cardiovascular","Cipla","AML-2608-K",4,14,20,"tablets",18,"3.20"),
            new Seed("MED-012","Losartan 50mg","Cardiovascular","Torrent","LOS-2607-L",3,65,20,"tablets",15,"7.40"),
            new Seed("MED-013","Montelukast 10mg","Respiratory","Glenmark","MON-2608-M",1,9,15,"tablets",16,"9.80"),
            new Seed("MED-014","Salbutamol Inhaler","Respiratory","Cipla","SAL-2606-N",0,7,10,"inhalers",10,"145.00"),
            new Seed("MED-015","Diclofenac Gel 30g","Topical Analgesic","Novartis","DCF-2609-O",2,34,12,"tubes",22,"78.00"),
            new Seed("MED-016","Calcium + Vitamin D3","Supplement","Mankind","CAL-2607-P",4,80,25,"tablets",20,"4.20"),
            new Seed("MED-017","Vitamin B Complex","Supplement","Abbott","VBC-2608-Q",2,22,20,"tablets",18,"3.50"),
            new Seed("MED-018","Ondansetron 4mg","Antiemetic","Intas","OND-2607-R",1,4,12,"tablets",14,"6.70"),
            new Seed("MED-019","Levothyroxine 50mcg","Thyroid","Abbott","LEV-2609-S",3,45,18,"tablets",24,"2.90"),
            new Seed("MED-020","Clotrimazole Cream 1%","Antifungal","Glenmark","CLO-2608-T",4,11,15,"tubes",21,"62.00")
        );
    }

    private void seedMedicineStock(MedicineStockRepository repository, SupplierRepository supplierRepository, List<Seed> seeds) {
        List<Supplier> suppliers = supplierRepository.findAllByOrderByNameAsc();
        for (Seed s : seeds) {
            if (repository.existsByMedicineCodeIgnoreCase(s.code())) continue;
            Supplier supplier = suppliers.isEmpty() ? null : suppliers.get(Math.min(s.supplierIndex(), suppliers.size()-1));
            repository.save(MedicineStock.builder().medicineCode(s.code()).medicineName(s.name()).category(s.category())
                    .batchNumber(s.batch()).supplierId(supplier == null ? null : supplier.getId())
                    .supplierName(supplier == null ? null : supplier.getName()).quantity(s.quantity()).reorderLevel(s.reorder())
                    .unit(s.unit()).manufacturingDate(LocalDate.now().minusMonths(6))
                    .expiryDate(LocalDate.now().plusMonths(s.expiryMonths())).unitPrice(new BigDecimal(s.price())).build());
        }
    }

    private void seedStockRequests(StockRequestRepository requests, MedicineStockRepository stock) {
        if (requests.count() > 0) return;
        stock.findByMedicineCodeIgnoreCase("MED-002").ifPresent(item -> requests.save(StockRequest.builder()
                .stockItemId(item.getId()).medicineCode(item.getMedicineCode()).medicineName(item.getMedicineName())
                .supplierId(item.getSupplierId()).supplierName(item.getSupplierName()).requestedQuantity(63)
                .receivedQuantity(0).unit(item.getUnit()).status(StockRequest.Status.REQUESTED)
                .notes("Seeded demo request: low stock replenishment awaiting approval/order.")
                .requestedBy("demo.staff@medistock.local").build()));
    }

    private void seedMedicineMasterAndInventory(MedicineRepository medicines, InventoryRepository inventory, List<Seed> seeds) {
        for (Seed s : seeds) {
            Medicine m = medicines.findByNameIgnoreCase(s.name()).orElseGet(() -> medicines.save(Medicine.builder()
                    .name(s.name()).category(s.category()).manufacturer(s.manufacturer())
                    .description(s.name() + " · sample catalogue item for MediStock operations")
                    .price(new BigDecimal(s.price())).reorderLevel(s.reorder()).build()));
            if (inventory.findByMedicineId(m.getId()).isEmpty()) {
                inventory.save(Inventory.builder().medicine(m).quantity(s.quantity()).reorderLevel(s.reorder()).build());
            }
        }
    }
}
