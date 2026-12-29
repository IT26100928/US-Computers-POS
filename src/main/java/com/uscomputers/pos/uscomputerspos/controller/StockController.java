
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.service.ProductService;
import com.uscomputers.pos.uscomputerspos.service.StockHistoryService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/stock")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
public class StockController {

    private final ProductService productService;
    private final StockHistoryService stockHistoryService;

    public StockController(
            ProductService productService,
            StockHistoryService stockHistoryService) {

        this.productService = productService;
        this.stockHistoryService = stockHistoryService;
    }

    // Display stock adjustment page
    @GetMapping("/adjust")
    public String showAdjustmentPage(Model model) {

        model.addAttribute(
                "products",
                productService.getAllProducts()
        );

        return "stock-adjustment";
    }

    // Perform stock adjustment
    @PostMapping("/adjust")
    public String adjustStock(
            @RequestParam Long productId,
            @RequestParam String adjustmentType,
            @RequestParam int quantity,
            @RequestParam String reason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            stockHistoryService.adjustStock(
                    productId,
                    adjustmentType,
                    quantity,
                    reason,
                    authentication.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Stock adjusted successfully!"
            );

            return "redirect:/products";

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/stock/adjust";
        }
    }

    // Display stock history
    @GetMapping("/history")
    public String stockHistory(Model model) {

        model.addAttribute(
                "histories",
                stockHistoryService.getAllStockHistory()
        );

        return "stock-history";
    }
}
