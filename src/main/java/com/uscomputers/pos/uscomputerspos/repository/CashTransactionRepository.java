package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.CashTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CashTransactionRepository
        extends JpaRepository<CashTransaction, Long> {

    List<CashTransaction> findByTransactionDateBetweenOrderByTransactionDateDesc(
            LocalDateTime startDate,
            LocalDateTime endDate
    );
    List<CashTransaction> findByDescriptionContainingIgnoreCase(
            String description
    );
    List<CashTransaction> findByTransactionTypeIgnoreCase(
            String transactionType
    );
    Optional<CashTransaction> findByExpenseId(Long expenseId);

}