
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Expense;
import com.uscomputers.pos.uscomputerspos.repository.ExpenseRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import com.uscomputers.pos.uscomputerspos.entity.CashTransaction;
import com.uscomputers.pos.uscomputerspos.repository.CashTransactionRepository;
import java.util.Set;
import java.util.Locale;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CashTransactionRepository cashTransactionRepository;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            CashTransactionRepository cashTransactionRepository) {

        this.expenseRepository = expenseRepository;
        this.cashTransactionRepository = cashTransactionRepository;
    }

    // Get all expenses
    public List<Expense> getAllExpenses() {
        return expenseRepository.findAllByOrderByExpenseDateDesc();
    }

    // Get expenses by date
    public List<Expense> getExpensesByDate(LocalDate date) {

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        return expenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDesc(
                        start,
                        end.minusNanos(1)
                );
    }

    // Save a new expense
    @Transactional
    public Expense saveExpense(Expense expense) {

        if (expense.getCategory() == null
                || expense.getCategory().isBlank()) {
            throw new RuntimeException(
                    "Expense category is required!"
            );
        }

        if (expense.getAmount() == null
                || expense.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "Expense amount must be greater than zero!"
            );
        }

        if (expense.getExpenseDate() == null) {
            expense.setExpenseDate(LocalDateTime.now());
        }

        expense.setCategory(expense.getCategory().trim());

        Expense savedExpense = expenseRepository.save(expense);

        synchronizeCashTransaction(savedExpense);

        expense.setPaymentMethod(
                validatePaymentMethod(expense.getPaymentMethod())
        );

        return savedExpense;
    }

    // Calculate total expenses for a date
    public BigDecimal calculateTotalExpenses(LocalDate date) {

        return getExpensesByDate(date).stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    // Get expenses by month
    public List<Expense> getExpensesByMonth(int year, int month) {

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1);

        return expenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDesc(
                        start.atStartOfDay(),
                        end.atStartOfDay().minusNanos(1)
                );
    }
    // Calculate monthly expenses grouped by category
    public Map<String, BigDecimal> calculateMonthlyExpenseByCategory(
            int year, int month) {

        Map<String, BigDecimal> categoryTotals = new HashMap<>();

        List<Expense> expenses = getExpensesByMonth(year, month);

        for (Expense expense : expenses) {

            String category = expense.getCategory();

            categoryTotals.merge(
                    category,
                    expense.getAmount(),
                    BigDecimal::add
            );
        }

        return categoryTotals;
    }

    // Get expense by ID
    public Expense getExpenseById(Long id) {

        return expenseRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Expense not found!")
                );
    }

    // Update existing expense
    @Transactional
    public Expense updateExpense(Long id, Expense updatedExpense) {

        Expense existing = getExpenseById(id);

        if (updatedExpense.getCategory() == null
                || updatedExpense.getCategory().isBlank()) {

            throw new RuntimeException(
                    "Expense category is required!"
            );
        }

        if (updatedExpense.getAmount() == null
                || updatedExpense.getAmount()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new RuntimeException(
                    "Expense amount must be greater than zero!"
            );
        }

        if (updatedExpense.getExpenseDate() == null) {

            throw new RuntimeException(
                    "Expense date is required!"
            );
        }

        existing.setCategory(
                updatedExpense.getCategory().trim()
        );

        existing.setDescription(
                updatedExpense.getDescription()
        );

        existing.setAmount(
                updatedExpense.getAmount()
        );

        existing.setExpenseDate(
                updatedExpense.getExpenseDate()
        );

        existing.setPaymentMethod(
                validatePaymentMethod(updatedExpense.getPaymentMethod())
        );

        // Preserve original recordedBy and createdAt

        Expense savedExpense = expenseRepository.save(existing);

        synchronizeCashTransaction(savedExpense);

        return savedExpense;
    }

    private void synchronizeCashTransaction(Expense expense) {

        var existingTransaction =
                cashTransactionRepository.findByExpenseId(expense.getId());

        if ("CASH".equalsIgnoreCase(expense.getPaymentMethod())) {

            CashTransaction transaction = existingTransaction
                    .orElseGet(CashTransaction::new);

            transaction.setTransactionType("EXPENSE");

            transaction.setAmount(
                    expense.getAmount().doubleValue()
            );

            transaction.setDescription(
                    "Expense: " + expense.getCategory()
                            + (expense.getDescription() != null
                            && !expense.getDescription().isBlank()
                            ? " - " + expense.getDescription()
                            : "")
            );

            transaction.setTransactionDate(expense.getExpenseDate());
            transaction.setUsername(expense.getRecordedBy());
            transaction.setExpenseId(expense.getId());

            cashTransactionRepository.save(transaction);

        } else {

            existingTransaction.ifPresent(transaction -> {

                // Preserve original transaction for audit history
                transaction.setTransactionType("VOIDED_EXPENSE");

                String description = transaction.getDescription();

                if (description == null
                        || !description.startsWith("REVERSED - ")) {

                    transaction.setDescription(
                            "REVERSED - " + (description == null ? "" : description)
                    );
                }

                // Keep expenseId to preserve the audit relationship
                cashTransactionRepository.save(transaction);
            });
        }
    }
    // Validate and normalize expense payment method
    private String validatePaymentMethod(String paymentMethod) {

        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new RuntimeException(
                    "Payment method is required!"
            );
        }

        String method = paymentMethod.trim().toUpperCase(Locale.ROOT);

        if (!Set.of(
                "CASH",
                "CARD",
                "BANK_TRANSFER",
                "OTHER"
        ).contains(method)) {

            throw new RuntimeException(
                    "Invalid expense payment method!"
            );
        }

        return method;
    }


}
