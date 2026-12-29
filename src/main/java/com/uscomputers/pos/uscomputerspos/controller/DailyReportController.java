package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Sale;
import com.uscomputers.pos.uscomputerspos.service.DailyReportService;
import com.uscomputers.pos.uscomputerspos.entity.SalesReturn;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.uscomputers.pos.uscomputerspos.service.ExpenseService;

@Controller
@RequestMapping("/reports")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class DailyReportController {

    private final DailyReportService dailyReportService;
    private final ExpenseService expenseService;


    public DailyReportController(
            DailyReportService dailyReportService,
            ExpenseService expenseService) {

        this.dailyReportService = dailyReportService;
        this.expenseService = expenseService;
    }

    @GetMapping("/daily")
    public String showDailyReport(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            Model model) {

        if (date == null) {
            date = LocalDate.now();
        }

        List<Sale> sales = dailyReportService.getSalesByDate(date);

        Map<String, Double> summary =
                dailyReportService.calculateDailySummary(date);

        model.addAttribute(
                "expenses",
                expenseService.getExpensesByDate(date)
        );

        model.addAttribute("selectedDate", date);
        model.addAttribute("sales", sales);
        model.addAttribute(
                "returns",
                dailyReportService.getReturnsByDate(date)
        );
        model.addAttribute("summary", summary);
        model.addAttribute("totalBills", sales.size());

        return "daily-report";
    }
    @GetMapping("/monthly")
    public String showMonthlyReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            Model model) {

        LocalDate today = LocalDate.now();

        if (year == null) {
            year = today.getYear();
        }

        if (month == null) {
            month = today.getMonthValue();
        }

        Map<String, Double> summary =
                dailyReportService.calculateMonthlySummary(year, month);

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        List<Sale> sales =
                dailyReportService.getSalesByMonth(year, month);
        List<SalesReturn> returns =
                dailyReportService.getReturnsByMonth(year, month);

        model.addAttribute(
                "expenses",
                expenseService.getExpensesByMonth(year, month)
        );

        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        model.addAttribute("summary", summary);
        model.addAttribute("sales", sales);
        model.addAttribute("returns", returns);
        model.addAttribute("totalBills", sales.size());
        // Monthly expense breakdown by category
        model.addAttribute(
                "expenseCategorySummary",
                expenseService.calculateMonthlyExpenseByCategory(year, month)
        );

        return "monthly-report";
    }
}