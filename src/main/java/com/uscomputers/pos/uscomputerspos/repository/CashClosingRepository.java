package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.CashClosing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashClosingRepository
        extends JpaRepository<CashClosing, Long> {

    List<CashClosing> findAllByOrderByClosingDateDesc();
    boolean existsByUsernameAndClosingDateBetween(
            String username,
            java.time.LocalDateTime start,
            java.time.LocalDateTime end
    );
    boolean existsByClosingDateBetween(
            java.time.LocalDateTime start,
            java.time.LocalDateTime end
    );
}