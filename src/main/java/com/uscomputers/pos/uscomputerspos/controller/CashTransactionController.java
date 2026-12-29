
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.CashTransaction;
import com.uscomputers.pos.uscomputerspos.service.CashTransactionService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

@Controller
@RequestMapping("/cash-management")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CASHIER')")
public class CashTransactionController {

    private final CashTransactionService cashTransactionService;

    public CashTransactionController(
            CashTransactionService cashTransactionService) {
        this.cashTransactionService = cashTransactionService;
    }

    @GetMapping
    public String showCashManagement(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) LocalDate date,
            Model model,Authentication authentication) {

        if (date == null) {
            date = LocalDate.now();
        }
        // Admins can view all transaction records.
// Cashiers can only view their own records.
        boolean canViewAll = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                                || authority.getAuthority().equals("ROLE_ADMIN")
                );

        if (!canViewAll) {
            username = authentication.getName();
        }

        model.addAttribute("selectedDate", date);

        model.addAttribute(
                "openingCash",
                cashTransactionService.calculateOpeningCashByDate(date)
        );

        model.addAttribute(
                "cashIn",
                cashTransactionService.calculateCashInByDate(date)
        );

        model.addAttribute(
                "cashOut",
                cashTransactionService.calculateCashOutByDate(date)
        );

        model.addAttribute(
                "cashSales",
                cashTransactionService.calculateCashSalesByDate(date)
        );

        model.addAttribute(
                "cashRefunds",
                cashTransactionService.calculateCashRefundsByDate(date)
        );

        model.addAttribute(
                "expectedCash",
                cashTransactionService.calculateExpectedCashByDate(date)
        );
        model.addAttribute(
                "transactions",
                cashTransactionService.searchTransactionsByDate(
                        date,
                        keyword,
                        type,
                        username
                )
        );

        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedUsername", username);

        return "cash-management";
    }

    @PostMapping("/save")
    public String saveTransaction(
            @RequestParam String transactionType,
            @RequestParam double amount,
            @RequestParam(required = false) String description,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            String normalizedType = transactionType == null
                    ? ""
                    : transactionType.trim().toUpperCase(Locale.ROOT);

            if (!Set.of(
                    "OPENING_CASH",
                    "CASH_IN",
                    "CASH_OUT"
            ).contains(normalizedType)) {

                throw new RuntimeException("Invalid transaction type!");
            }

// Only Admin and Super Admin can set opening cash
            boolean isAdmin = authentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                                    || authority.getAuthority().equals("ROLE_ADMIN")
                    );

            if ("OPENING_CASH".equals(normalizedType) && !isAdmin) {

                throw new RuntimeException(
                        "Only Admin or Super Admin can record opening cash!"
                );
            }

            CashTransaction transaction = new CashTransaction();

            transaction.setTransactionType(normalizedType);
            transaction.setAmount(amount);
            transaction.setDescription(description);
            transaction.setUsername(authentication.getName());

            cashTransactionService.saveTransaction(transaction);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Cash transaction saved successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/cash-management";
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void exportTransactions(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String username,
            HttpServletResponse response) throws IOException {

        if (date == null) {
            date = LocalDate.now();
        }

        var transactions =
                cashTransactionService.searchTransactionsByDate(
                        date, keyword, type, username
                );

        response.setContentType("text/csv");
        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=cash-transactions.csv"
        );

        var writer = response.getWriter();

        writer.println("Date,Type,Amount,Description,Username");

        for (CashTransaction transaction : transactions) {

            writer.println(
                    "\"" + transaction.getTransactionDate() + "\","
                            + "\"" + transaction.getTransactionType() + "\","
                            + transaction.getAmount() + ","
                            + "\"" + (transaction.getDescription() == null
                            ? ""
                            : transaction.getDescription().replace("\"", "\"\"")) + "\","
                            + "\"" + (transaction.getUsername() == null
                            ? ""
                            : transaction.getUsername().replace("\"", "\"\"")) + "\""
            );
        }

        writer.flush();
    }
}
