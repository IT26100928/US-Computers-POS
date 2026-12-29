
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Sale;
import com.uscomputers.pos.uscomputerspos.entity.SaleItem;
import com.uscomputers.pos.uscomputerspos.entity.SalesReturn;

import com.uscomputers.pos.uscomputerspos.repository.DailyReportRepository;
import com.uscomputers.pos.uscomputerspos.repository.SaleItemRepository;
import com.uscomputers.pos.uscomputerspos.repository.SalesReturnRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.uscomputers.pos.uscomputerspos.entity.Expense;
import com.uscomputers.pos.uscomputerspos.repository.ExpenseRepository;
import java.math.BigDecimal;

@Service
public class DailyReportService {

    private final DailyReportRepository dailyReportRepository;
    private final SaleItemRepository saleItemRepository;
    private final SalesReturnRepository salesReturnRepository;
    private final ExpenseRepository expenseRepository;

    public DailyReportService(
            DailyReportRepository dailyReportRepository,
            SaleItemRepository saleItemRepository,
            SalesReturnRepository salesReturnRepository,
            ExpenseRepository expenseRepository) {

        this.dailyReportRepository = dailyReportRepository;
        this.saleItemRepository = saleItemRepository;
        this.salesReturnRepository = salesReturnRepository;
        this.expenseRepository = expenseRepository;
    }

    // Get sales by date
    public List<Sale> getSalesByDate(LocalDate date) {

        LocalDateTime startDate = date.atStartOfDay();
        LocalDateTime endDate = date.plusDays(1).atStartOfDay();

        return dailyReportRepository
                .findBySaleDateBetweenOrderBySaleDateDesc(
                        startDate,
                        endDate.minusNanos(1)
                );
    }

    // Get all sales
    public List<Sale> getAllSales() {
        return dailyReportRepository.findAll();
    }

    // Get returns by date
    public List<SalesReturn> getReturnsByDate(LocalDate date) {

        LocalDateTime startDate = date.atStartOfDay();
        LocalDateTime endDate = date.plusDays(1).atStartOfDay();

        return salesReturnRepository.findByReturnDateBetween(
                startDate,
                endDate.minusNanos(1)
        );
    }

    public Map<String, Double> calculateDailySummary(LocalDate date) {

        List<Sale> sales = getSalesByDate(date);
        List<SalesReturn> returns = getReturnsByDate(date);

        double totalExpenses = calculateExpenseTotal(
                date.atStartOfDay(),
                date.plusDays(1).atStartOfDay()
        );

        return calculateSummary(sales, returns, totalExpenses);
    }

    public Map<String, Double> calculateMonthlySummary(
            int year, int month) {

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1);

        List<Sale> sales = getSalesByMonth(year, month);
        List<SalesReturn> returns = getReturnsByMonth(year, month);

        double totalExpenses = calculateExpenseTotal(
                start.atStartOfDay(),
                end.atStartOfDay()
        );

        return calculateSummary(sales, returns, totalExpenses);
    }

    // Shared summary calculation
    private Map<String, Double> calculateSummary(
            List<Sale> sales,
            List<SalesReturn> returns,
            double totalExpenses) {

        double totalSales = 0;
        double totalDiscounts = 0;
        double totalCost = 0;

        double totalRefunds = 0;
        double returnedProductCost = 0;

        double cashSales = 0;
        double cardSales = 0;
        double otherPayments = 0;

        // Calculate sales, discounts, costs and payment methods
        for (Sale sale : sales) {

            double amount = sale.getTotalAmount();

            totalSales += amount;
            totalDiscounts += sale.getDiscount();

            // Payment method breakdown
            String paymentMethod = sale.getPaymentMethod();

            if (paymentMethod != null) {

                switch (paymentMethod.trim().toUpperCase()) {

                    case "CASH":
                        cashSales += amount;
                        break;

                    case "CARD":
                        cardSales += amount;
                        break;

                    default:
                        otherPayments += amount;
                        break;
                }

            } else {
                otherPayments += amount;
            }

            // Calculate product buying costs
            List<SaleItem> items =
                    saleItemRepository.findBySaleId(sale.getId());

            for (SaleItem item : items) {

                totalCost +=
                        item.getBuyingPrice() * item.getQuantity();
            }
        }

        // Calculate refunds and returned product costs
        for (SalesReturn salesReturn : returns) {

            totalRefunds += salesReturn.getRefundAmount();

            SaleItem item = salesReturn.getSaleItem();

            returnedProductCost +=
                    item.getBuyingPrice() * salesReturn.getQuantity();
        }

        // Calculate net figures
        double netSales = totalSales - totalRefunds;

        double netCost = totalCost - returnedProductCost;

        double grossProfit = netSales - netCost;

        double netProfit = grossProfit - totalExpenses;

        // Prepare summary
        Map<String, Double> summary = new HashMap<>();

        summary.put("totalSales", totalSales);
        summary.put("totalDiscounts", totalDiscounts);

        summary.put("totalCost", totalCost);
        summary.put("totalRefunds", totalRefunds);

        summary.put("netSales", netSales);
        summary.put("netCost", netCost);

        summary.put("grossProfit", grossProfit);

        summary.put("totalExpenses", totalExpenses);
        summary.put("netProfit", netProfit);

        // Payment breakdown
        summary.put("cashSales", cashSales);
        summary.put("cardSales", cardSales);
        summary.put("otherPayments", otherPayments);

        return summary;
    }

    // Get sales by month
    public List<Sale> getSalesByMonth(int year, int month) {

        LocalDate start = LocalDate.of(year, month, 1);

        LocalDateTime startDate = start.atStartOfDay();
        LocalDateTime endDate =
                start.plusMonths(1).atStartOfDay();

        return dailyReportRepository
                .findBySaleDateBetweenOrderBySaleDateDesc(
                        startDate,
                        endDate.minusNanos(1)
                );
    }

    // Get returns by month
    public List<SalesReturn> getReturnsByMonth(
            int year, int month) {

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1);

        return salesReturnRepository.findByReturnDateBetween(
                start.atStartOfDay(),
                end.atStartOfDay().minusNanos(1)
        );
    }
    private double calculateExpenseTotal(
            LocalDateTime start,
            LocalDateTime end) {

        return expenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDesc(
                        start,
                        end.minusNanos(1)
                )
                .stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .doubleValue();
    }
}
