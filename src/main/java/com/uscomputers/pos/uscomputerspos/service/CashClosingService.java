
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.CashClosing;
import com.uscomputers.pos.uscomputerspos.repository.CashClosingRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CashClosingService {

    private final CashClosingRepository cashClosingRepository;

    public CashClosingService(
            CashClosingRepository cashClosingRepository) {

        this.cashClosingRepository = cashClosingRepository;
    }

    // Save and validate shared cash closing
    @Transactional
    public CashClosing saveClosing(CashClosing closing) {

        if (closing == null) {
            throw new IllegalArgumentException(
                    "Cash closing information is required!"
            );
        }

        // Validate expected and actual cash
        if (!Double.isFinite(closing.getExpectedCash())
                || !Double.isFinite(closing.getActualCash())) {

            throw new IllegalArgumentException(
                    "Invalid cash amount!"
            );
        }

        if (closing.getExpectedCash() < 0
                || closing.getActualCash() < 0) {

            throw new IllegalArgumentException(
                    "Cash amounts cannot be negative!"
            );
        }

        // Validate username
        if (closing.getUsername() == null
                || closing.getUsername().isBlank()) {

            throw new IllegalArgumentException(
                    "Username is required!"
            );
        }

        // Calculate difference automatically
        double difference = BigDecimal
                .valueOf(closing.getActualCash())
                .subtract(
                        BigDecimal.valueOf(closing.getExpectedCash())
                )
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();

        closing.setDifference(difference);

        // Use today's date as the unique shared drawer identifier
        LocalDate today = LocalDate.now();

        closing.setClosingDay(today);

        // Check whether the shop has already closed today
        if (hasClosedToday()) {

            throw new RuntimeException(
                    "The shop cash drawer has already been closed today!"
            );
        }

        // Save and immediately check the database unique constraint
        try {

            return cashClosingRepository.saveAndFlush(closing);

        } catch (DataIntegrityViolationException e) {

            throw new RuntimeException(
                    "The shop cash drawer has already been closed today. "
                            + "Another user may have completed the closing.",
                    e
            );
        }
    }

    // Get all cash closing records
    public List<CashClosing> getAllClosings() {

        return cashClosingRepository
                .findAllByOrderByClosingDateDesc();
    }

    // Check whether the shared shop cash drawer has closed today
    public boolean hasClosedToday() {

        LocalDate today = LocalDate.now();

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        return cashClosingRepository.existsByClosingDateBetween(
                start,
                end
        );
    }

    // Maintain compatibility with existing controller calls
    public boolean hasClosedToday(String username) {

        return hasClosedToday();
    }
}
