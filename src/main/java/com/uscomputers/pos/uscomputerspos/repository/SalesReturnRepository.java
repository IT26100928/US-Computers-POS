package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.SalesReturn;
import com.uscomputers.pos.uscomputerspos.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;

import java.util.List;

public interface SalesReturnRepository extends JpaRepository<SalesReturn, Long> {

    List<SalesReturn> findBySaleItem(SaleItem saleItem);

    List<SalesReturn> findBySaleId(Long saleId);

    List<SalesReturn> findByReturnDateBetween(
            LocalDateTime startDate,
            LocalDateTime endDate
    );
}