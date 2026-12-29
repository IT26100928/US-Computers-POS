
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.CashClosing;
import com.uscomputers.pos.uscomputerspos.service.CashClosingService;
import com.uscomputers.pos.uscomputerspos.service.CashTransactionService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/cash-management/closing")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CASHIER')")
public class CashClosingController {

    private final CashClosingService cashClosingService;
    private final CashTransactionService cashTransactionService;

    public CashClosingController(
            CashClosingService cashClosingService,
            CashTransactionService cashTransactionService) {

        this.cashClosingService = cashClosingService;
        this.cashTransactionService = cashTransactionService;
    }

    // Display Cash Closing page

    @GetMapping
    public String showClosing(
            Model model,
            Authentication authentication,
            @RequestParam(required = false) LocalDate date) {

        String username = authentication.getName();

        LocalDate today = LocalDate.now();

        if (date == null) {
            date = today;
        }

        // Get all closing records safely
        List<CashClosing> allClosings =
                cashClosingService.getAllClosings();

        if (allClosings == null) {
            allClosings = List.of();
        }

        // Remove null records and records without closing dates
        List<CashClosing> validClosings = allClosings.stream()
                .filter(closing -> closing != null)
                .filter(closing -> closing.getClosingDate() != null)
                .toList();

        // Find today's closing for the entire shared cash drawer
        CashClosing todayClosing = validClosings.stream()
                .filter(closing ->
                        closing.getClosingDate()
                                .toLocalDate().equals(today)
                )
                .findFirst()
                .orElse(null);

        model.addAttribute("todayClosing", todayClosing);

        // Check whether the entire shop has already closed today
        model.addAttribute(
                "alreadyClosed",
                cashClosingService.hasClosedToday()
        );

        // Calculate today's expected cash
        model.addAttribute(
                "expectedCash",
                cashTransactionService.calculateExpectedCashByDate(today)
        );

        // Filter shared cash closing history by selected date
        LocalDate finalDate = date;
        List<CashClosing> closings = validClosings.stream()
                .filter(closing ->
                        closing.getClosingDate()
                                .toLocalDate().equals(finalDate)
                )
                .toList();

        model.addAttribute("closings", closings);
        model.addAttribute("selectedDate", date);

        return "cash-closing";
    }


    // Save Cash Closing
    @PostMapping("/save")
    public String saveClosing(
            @RequestParam double actualCash,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            String username = authentication.getName();

            // Validate physical cash
            if (!Double.isFinite(actualCash) || actualCash < 0) {

                throw new IllegalArgumentException(
                        "Enter a valid non-negative cash amount!"
                );
            }

            // Prevent duplicate daily closing
            if (cashClosingService.hasClosedToday(username)) {

                throw new IllegalArgumentException(
                        "You have already completed cash closing today!"
                );
            }

            // Calculate expected cash directly from transactions
            double expectedCash =
                    cashTransactionService.calculateExpectedCashByDate(
                            LocalDate.now()
                    );

            CashClosing closing = new CashClosing();

            closing.setExpectedCash(expectedCash);
            closing.setActualCash(actualCash);

            // Difference is calculated inside CashClosingService
            closing.setUsername(username);

            cashClosingService.saveClosing(closing);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Cash closing saved successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/cash-management/closing";
    }

    // Export Cash Closing History
    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void exportCashClosings(
            @RequestParam(required = false) LocalDate date,
            HttpServletResponse response) throws IOException {

        if (date == null) {
            date = LocalDate.now();
        }

        final LocalDate selectedDate = date;

        var closings = cashClosingService.getAllClosings()
                .stream()
                .filter(closing ->
                        closing.getClosingDate() != null
                                && closing.getClosingDate().toLocalDate()
                                .equals(selectedDate)
                )
                .toList();

        response.setContentType("text/csv");
        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=cash-closings.csv"
        );

        var writer = response.getWriter();

        writer.println(
                "Closing Date,Username,Expected Cash,Actual Cash,Difference"
        );

        for (CashClosing closing : closings) {

            writer.println(
                    "\"" + closing.getClosingDate() + "\","
                            + "\"" + csvEscape(closing.getUsername()) + "\","
                            + closing.getExpectedCash() + ","
                            + closing.getActualCash() + ","
                            + closing.getDifference()
            );
        }

        writer.flush();
    }

    // Escape CSV text
    private String csvEscape(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\"", "\"\"");
    }
}
