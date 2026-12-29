package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DailyReportRepository extends JpaRepository<Sale, Long> {

    List<Sale> findBySaleDateBetweenOrderBySaleDateDesc(
            LocalDateTime startDate,
            LocalDateTime endDate
    );

}