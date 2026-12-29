
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.CashTransaction;
import com.uscomputers.pos.uscomputerspos.repository.CashTransactionRepository;
import com.uscomputers.pos.uscomputerspos.repository.SaleRepository;
import com.uscomputers.pos.uscomputerspos.entity.Sale;
import com.uscomputers.pos.uscomputerspos.entity.SalesReturn;
import com.uscomputers.pos.uscomputerspos.repository.SalesReturnRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class CashTransactionService {

    private final CashTransactionRepository cashTransactionRepository;
    private final SaleRepository saleRepository;
    private final SalesReturnRepository salesReturnRepository;

    public CashTransactionService(
            CashTransactionRepository cashTransactionRepository,
            SaleRepository saleRepository,
            SalesReturnRepository salesReturnRepository) {

        this.cashTransactionRepository = cashTransactionRepository;
        this.saleRepository = saleRepository;
        this.salesReturnRepository = salesReturnRepository;
    }

    public CashTransaction saveTransaction(CashTransaction transaction) {

        // Validate amount
        if (!Double.isFinite(transaction.getAmount())
                || transaction.getAmount() <= 0) {

            throw new RuntimeException(
                    "Amount must be a valid number greater than zero!"
            );
        }

        // Validate transaction type
        if (transaction.getTransactionType() == null) {
            throw new RuntimeException("Transaction type is required!");
        }

        String type = transaction.getTransactionType()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!List.of(
                "OPENING_CASH",
                "CASH_IN",
                "CASH_OUT"
        ).contains(type)) {

            throw new RuntimeException("Invalid transaction type!");
        }

        // Validate username
        if (transaction.getUsername() == null
                || transaction.getUsername().isBlank()) {

            throw new RuntimeException("Username is required!");
        }

        transaction.setTransactionType(type);

        return cashTransactionRepository.save(transaction);
    }

    public List<CashTransaction> getTodayTransactions() {

        LocalDate today = LocalDate.now();

        return cashTransactionRepository
                .findByTransactionDateBetweenOrderByTransactionDateDesc(
                        today.atStartOfDay(),
                        today.plusDays(1).atStartOfDay().minusNanos(1)
                );
    }

    public double calculateTodayOpeningCash() {

        return getTodayTransactions().stream()
                .filter(t -> "OPENING_CASH".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }

    public double calculateTodayCashIn() {

        return getTodayTransactions().stream()
                .filter(t -> "CASH_IN".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }

    public double calculateTodayCashOut() {

        return getTodayTransactions().stream()
                .filter(t ->
                        "CASH_OUT".equals(t.getTransactionType())
                        || "EXPENSE".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }

    public double calculateExpectedCash() {
        return calculateTodayOpeningCash()
                + calculateTodayCashIn()
                + calculateTodayCashSales()
                - calculateTodayCashOut()
                - calculateTodayCashRefunds();
    }
    public double calculateTodayCashSales() {

        LocalDate today = LocalDate.now();

        return saleRepository
                .findAllByOrderBySaleDateDesc()
                .stream()
                .filter(sale ->
                        sale.getSaleDate() != null
                                && sale.getSaleDate().toLocalDate().equals(today)
                                && "CASH".equalsIgnoreCase(sale.getPaymentMethod()))
                .mapToDouble(Sale::getTotalAmount)
                .sum();
    }
    public double calculateTodayCashRefunds() {

        LocalDate today = LocalDate.now();

        return salesReturnRepository.findByReturnDateBetween(
                        today.atStartOfDay(),
                        today.plusDays(1).atStartOfDay().minusNanos(1)
                ).stream()
                .filter(returnItem ->
                        "CASH".equalsIgnoreCase(
                                returnItem.getSale().getPaymentMethod()
                        ))
                .mapToDouble(SalesReturn::getRefundAmount)
                .sum();
    }
    public List<CashTransaction> getTransactionsByDate(LocalDate date) {

        LocalDateTime start = date.atStartOfDay();

        LocalDateTime end = date.plusDays(1)
                .atStartOfDay()
                .minusNanos(1);

        return cashTransactionRepository
                .findByTransactionDateBetweenOrderByTransactionDateDesc(
                        start,
                        end
                );
    }
    public double calculateOpeningCashByDate(LocalDate date) {

        return getTransactionsByDate(date).stream()
                .filter(t -> "OPENING_CASH".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }
    public double calculateCashInByDate(LocalDate date) {

        return getTransactionsByDate(date).stream()
                .filter(t -> "CASH_IN".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }
    public double calculateCashOutByDate(LocalDate date) {

        return getTransactionsByDate(date).stream()
                .filter(t ->
                        "CASH_OUT".equals(t.getTransactionType())
                                || "EXPENSE".equals(t.getTransactionType()))
                .mapToDouble(CashTransaction::getAmount)
                .sum();
    }
    public double calculateCashSalesByDate(LocalDate date) {

        return saleRepository
                .findAllByOrderBySaleDateDesc()
                .stream()
                .filter(sale ->
                        sale.getSaleDate() != null
                                && sale.getSaleDate().toLocalDate().equals(date)
                                && "CASH".equalsIgnoreCase(sale.getPaymentMethod()))
                .mapToDouble(Sale::getTotalAmount)
                .sum();
    }
    public double calculateCashRefundsByDate(LocalDate date) {

        return salesReturnRepository.findByReturnDateBetween(
                        date.atStartOfDay(),
                        date.plusDays(1).atStartOfDay().minusNanos(1)
                ).stream()
                .filter(returnItem ->
                        "CASH".equalsIgnoreCase(
                                returnItem.getSale().getPaymentMethod()
                        ))
                .mapToDouble(SalesReturn::getRefundAmount)
                .sum();
    }
    public double calculateExpectedCashByDate(LocalDate date) {

        return calculateOpeningCashByDate(date)
                + calculateCashInByDate(date)
                + calculateCashSalesByDate(date)
                - calculateCashOutByDate(date)
                - calculateCashRefundsByDate(date);
    }
    public List<CashTransaction> searchTransactions(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getTodayTransactions();
        }

        return cashTransactionRepository
                .findByDescriptionContainingIgnoreCase(keyword.trim());
    }
    public List<CashTransaction> getTransactionsByType(String type) {

        return cashTransactionRepository
                .findByTransactionTypeIgnoreCase(type);
    }
    public List<CashTransaction> searchTransactionsByDate(
            LocalDate date,
            String keyword,
            String type,
            String username) {

        return getTransactionsByDate(date).stream()
                .filter(transaction -> {
                    boolean matchesUsername =
                            username == null || username.isBlank()
                                    || (transaction.getUsername() != null
                                    && transaction.getUsername()
                                    .toLowerCase(Locale.ROOT)
                                    .contains(username.trim().toLowerCase(Locale.ROOT)));

                    boolean matchesKeyword =
                            keyword == null || keyword.isBlank()
                                    || (transaction.getDescription() != null
                                    && transaction.getDescription()
                                    .toLowerCase(Locale.ROOT)
                                    .contains(keyword.trim().toLowerCase(Locale.ROOT)));

                    boolean matchesType =
                            type == null || type.isBlank()
                                    || transaction.getTransactionType()
                                    .equalsIgnoreCase(type);

                    return matchesKeyword && matchesType && matchesUsername;
                })
                .toList();
    }
}
