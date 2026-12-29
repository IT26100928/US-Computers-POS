
package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.SaleItem;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SaleItemRepository
        extends JpaRepository<SaleItem, Long> {

    List<SaleItem> findBySaleId(Long saleId);

    // Lock sale item while processing a return
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SaleItem s WHERE s.id = :id")
    Optional<SaleItem> findByIdForUpdate(@Param("id") Long id);

    boolean existsByProductId(Long id);
}
