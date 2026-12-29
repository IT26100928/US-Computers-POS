
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Sale;
import com.uscomputers.pos.uscomputerspos.entity.SaleItem;

import com.uscomputers.pos.uscomputerspos.service.SaleService;
import com.uscomputers.pos.uscomputerspos.service.SaleItemService;
import com.uscomputers.pos.uscomputerspos.service.SalesReturnService;

import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.HashMap;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/sales-returns")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CASHIER')")
public class SalesReturnController {

    private final SalesReturnService salesReturnService;
    private final SaleService saleService;
    private final SaleItemService saleItemService;

    public SalesReturnController(
            SalesReturnService salesReturnService,
            SaleService saleService,
            SaleItemService saleItemService) {

        this.salesReturnService = salesReturnService;
        this.saleService = saleService;
        this.saleItemService = saleItemService;
    }

    // Display all returns
    @GetMapping
    public String getAllReturns(Model model) {

        model.addAttribute(
                "returns",
                salesReturnService.getAllReturns()
        );

        return "sales-returns";
    }

    // Display return form
    @GetMapping("/new")
    public String showReturnForm() {
        return "sales-return-form";
    }

    // Search original bill
    @PostMapping("/search")
    public String searchBill(
            @RequestParam String billNumber,
            Model model) {

        try {

            if (billNumber == null || billNumber.isBlank()) {
                model.addAttribute(
                        "error",
                        "Please enter a bill number!"
                );

                return "sales-return-form";
            }

            Sale sale = saleService.getSaleByBillNumber(
                    billNumber.trim()
            );

            var items = saleItemService.getItemsBySaleId(
                    sale.getId()
            );

            if (items == null || items.isEmpty()) {
                model.addAttribute(
                        "error",
                        "No products found in this bill!"
                );

                return "sales-return-form";
            }

            Map<Long, Integer> returnedQuantities = new HashMap<>();

            for (SaleItem item : items) {

                int returned =
                        salesReturnService.getReturnedQuantity(item);

                returnedQuantities.put(item.getId(), returned);
            }

            model.addAttribute("sale", sale);
            model.addAttribute("items", items);
            model.addAttribute(
                    "returnedQuantities",
                    returnedQuantities
            );

        } catch (RuntimeException e) {

            model.addAttribute(
                    "error",
                    "Bill not found. Please check the bill number."
            );
        }

        return "sales-return-form";
    }

    // Process product return
    @PostMapping("/process")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public String processReturn(
            @RequestParam Long saleItemId,
            @RequestParam int quantity,
            @RequestParam String reason,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            SaleItem saleItem =
                    saleItemService.getSaleItemById(saleItemId);

            salesReturnService.processReturn(
                    saleItem,
                    quantity,
                    reason,
                    authentication.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Product returned successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/sales-returns";
    }
}
