package com.medistock.medistock.repository;

import com.medistock.medistock.entity.MedicineStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface MedicineStockRepository extends JpaRepository<MedicineStock, Long> {
    List<MedicineStock> findAllByOrderByMedicineNameAsc();
    boolean existsByMedicineCodeIgnoreCase(String medicineCode);
    Optional<MedicineStock> findByMedicineCodeIgnoreCase(String medicineCode);
    Optional<MedicineStock> findByMedicineNameIgnoreCase(String medicineName);
    List<MedicineStock> findAllByMedicineNameIgnoreCase(String medicineName);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MedicineStock s where s.id = :id")
    Optional<MedicineStock> findByIdForUpdate(@Param("id") Long id);
}
