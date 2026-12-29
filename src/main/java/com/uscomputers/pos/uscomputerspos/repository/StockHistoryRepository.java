
package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.StockHistory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockHistoryRepository
        extends JpaRepository<StockHistory, Long> {

    // Get stock history for a product
    List<StockHistory> findByProductIdOrderByCreatedAtDesc(
            Long productId
    );

    // Check whether a product has stock history
    boolean existsByProductId(Long productId);


}
