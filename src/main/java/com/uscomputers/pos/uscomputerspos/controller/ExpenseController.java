
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Expense;
import com.uscomputers.pos.uscomputerspos.service.ExpenseService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.RequestParam;
import java.math.BigDecimal;

@Controller
@RequestMapping("/expenses")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }


    @GetMapping
    public String listExpenses(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String category,
            Model model) {

        List<Expense> expenses = expenseService.getAllExpenses();

        // Filter by expense date
        if (date != null) {
            expenses = expenses.stream()
                    .filter(e -> e.getExpenseDate() != null
                            && e.getExpenseDate().toLocalDate().equals(date))
                    .toList();
        }

        // Filter by expense category
        if (category != null && !category.isBlank()) {
            expenses = expenses.stream()
                    .filter(e -> e.getCategory() != null
                            && e.getCategory().equalsIgnoreCase(category))
                    .toList();
        }
        // Calculate total of filtered expenses
        BigDecimal totalExpenseAmount = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("totalExpenseAmount", totalExpenseAmount);
        model.addAttribute("expenses", expenses);
        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedCategory", category);

        model.addAttribute("expenses", expenses);
        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedCategory", category);

        return "expenses";
    }


    // Display expense form
    @GetMapping("/new")
    public String showExpenseForm(Model model) {

        model.addAttribute("expense", new Expense());
        model.addAttribute("isEdit", false);

        return "add-expense";
    }

    // Save expense
    @PostMapping("/save")
    public String saveExpense(
            @ModelAttribute Expense expense,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            expense.setRecordedBy(authentication.getName());

            expenseService.saveExpense(expense);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Expense recorded successfully!"
            );

            return "redirect:/expenses";

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/expenses/new";
        }
    }

    // Show Edit Expense Form
    @GetMapping("/edit/{id}")
    public String showEditExpenseForm(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            model.addAttribute(
                    "expense",
                    expenseService.getExpenseById(id)
            );

            model.addAttribute("isEdit", true);

            return "add-expense";

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Expense record not found!"
            );

            return "redirect:/expenses";
        }
    }

    // Update Existing Expense
    @PostMapping("/update/{id}")
    public String updateExpense(
            @PathVariable Long id,
            @ModelAttribute Expense expense,
            RedirectAttributes redirectAttributes) {

        try {

            expenseService.updateExpense(id, expense);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Expense updated successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/expenses";
    }

}
