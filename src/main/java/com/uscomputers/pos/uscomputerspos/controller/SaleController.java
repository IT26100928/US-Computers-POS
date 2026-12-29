
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.service.*;
import com.uscomputers.pos.uscomputerspos.entity.Sale;
import com.uscomputers.pos.uscomputerspos.entity.SaleItem;
import com.uscomputers.pos.uscomputerspos.entity.Product;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.LinkedHashMap;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;


@Controller
@RequestMapping("/sales")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CASHIER')")
public class SaleController {

    private final SaleService saleService;
    private final ProductService productService;
    private final SaleItemService saleItemService;
    private final DiscountSettingService discountSettingService;
    private final ShopSettingsService shopSettingsService;
    private final StockHistoryService stockHistoryService;


    public SaleController(
            SaleService saleService,
            ProductService productService,
            SaleItemService saleItemService,
            DiscountSettingService discountSettingService,
            ShopSettingsService shopSettingsService,
            StockHistoryService stockHistoryService) {

        this.saleService = saleService;
        this.productService = productService;
        this.saleItemService = saleItemService;
        this.discountSettingService = discountSettingService;
        this.shopSettingsService = shopSettingsService;
        this.stockHistoryService = stockHistoryService;
    }

    @GetMapping
    public String getAllSales(Model model) {
        model.addAttribute("sales", saleService.getAllSales());
        return "sales";
    }

    @GetMapping("/new")
    public String showSaleForm(
            Model model,
            Authentication authentication) {

        model.addAttribute("products", productService.getAllProducts());

        boolean canQuickSale = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                                || authority.getAuthority().equals("ROLE_ADMIN")
                );

        model.addAttribute("canQuickSale", canQuickSale);

        return "new-sale";
    }


    @PostMapping("/save")
    @Transactional
    public String saveSale(

            @RequestParam(value = "productIds", required = false)
            List<Long> productIds,

            @RequestParam(value = "quantities", required = false)
            List<Integer> quantities,

            @RequestParam(value = "quickItemName", required = false)
            String quickItemName,

            @RequestParam(value = "quickItemQuantity", required = false)
            Integer quickItemQuantity,

            @RequestParam(value = "quickItemBuyingPrice", required = false)
            Double quickItemBuyingPrice,

            @RequestParam(value = "quickItemSellingPrice", required = false)
            Double quickItemSellingPrice,

            @RequestParam(value = "quickItemWarranty", required = false)
            String quickItemWarranty,

            @RequestParam double discount,
            @RequestParam String paymentMethod,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        // Handle empty registered product lists
        if (productIds == null) {
            productIds = List.of();
        }

        if (quantities == null) {
            quantities = List.of();
        }

        if (productIds.size() != quantities.size()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Invalid product information!");
            return "redirect:/sales/new";
        }

        // Combine duplicate product IDs to prevent overselling
        Map<Long, Integer> combinedQuantities = new LinkedHashMap<>();

        for (int i = 0; i < productIds.size(); i++) {

            Long productId = productIds.get(i);
            Integer quantity = quantities.get(i);

            if (productId == null || quantity == null || quantity <= 0) {
                redirectAttributes.addFlashAttribute(
                        "error", "Invalid product or quantity!");
                return "redirect:/sales/new";
            }

            int combinedQuantity;

            try {
                combinedQuantity = Math.addExact(
                        combinedQuantities.getOrDefault(productId, 0),
                        quantity
                );
            } catch (ArithmeticException e) {
                redirectAttributes.addFlashAttribute(
                        "error", "Product quantity is too large!");
                return "redirect:/sales/new";
            }

            combinedQuantities.put(productId, combinedQuantity);
        }

        // Check whether a Quick Sale item was entered
        boolean hasQuickSale = quickItemName != null
                && !quickItemName.isBlank();
        // Only Admin and Super Admin can create Quick Sale items
        boolean canQuickSale = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                                || authority.getAuthority().equals("ROLE_ADMIN")
                );

        if (hasQuickSale && !canQuickSale) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "You do not have permission to create Quick Sale items!"
            );

            return "redirect:/sales/new";
        }

        if (hasQuickSale) {

            if (quickItemName.trim().length() > 200
                    || quickItemWarranty != null
                    && quickItemWarranty.length() > 100
                    || quickItemQuantity == null
                    || quickItemBuyingPrice == null
                    || quickItemSellingPrice == null
                    || quickItemQuantity <= 0
                    || !Double.isFinite(quickItemBuyingPrice)
                    || !Double.isFinite(quickItemSellingPrice)
                    || quickItemBuyingPrice < 0
                    || quickItemSellingPrice <= 0) {

                redirectAttributes.addFlashAttribute(
                        "error", "Invalid Quick Sale item details!");
                return "redirect:/sales/new";
            }

        } else if (quickItemQuantity != null
                || quickItemBuyingPrice != null
                || quickItemSellingPrice != null) {

            redirectAttributes.addFlashAttribute(
                    "error", "Please enter the Quick Sale item name!");
            return "redirect:/sales/new";
        }

        // At least one registered or Quick Sale item is required
        if (combinedQuantities.isEmpty() && !hasQuickSale) {
            redirectAttributes.addFlashAttribute(
                    "error", "Please add at least one sale item!");
            return "redirect:/sales/new";
        }

        // Validate payment method
        if (!"CASH".equals(paymentMethod)
                && !"CARD".equals(paymentMethod)) {

            redirectAttributes.addFlashAttribute(
                    "error", "Invalid payment method!");
            return "redirect:/sales/new";
        }

        double subtotal = 0;

        Map<Long, Product> registeredProducts = new LinkedHashMap<>();

        // Validate registered products and calculate subtotal
        for (Map.Entry<Long, Integer> entry :
                combinedQuantities.entrySet()) {

            Product product =
                    productService.getProductById(entry.getKey());

            int quantity = entry.getValue();

            if (quantity > product.getStockQuantity()) {
                redirectAttributes.addFlashAttribute(
                        "error",
                        "Insufficient stock for "
                                + product.getProductName());
                return "redirect:/sales/new";
            }

            registeredProducts.put(product.getId(), product);

            subtotal += product.getSellingPrice() * quantity;
        }

        // Add Quick Sale item to subtotal
        if (hasQuickSale) {
            subtotal += quickItemSellingPrice * quickItemQuantity;
        }

        if (!Double.isFinite(subtotal)
                || !Double.isFinite(discount)) {

            redirectAttributes.addFlashAttribute(
                    "error", "Invalid sale amount!");
            return "redirect:/sales/new";
        }

        // Validate discount limit
        double maximumDiscountPercentage =
                discountSettingService.getSettings()
                        .getMaximumDiscount();

        double maximumAllowedDiscount =
                subtotal * maximumDiscountPercentage / 100;

        if (discount < 0 || discount > maximumAllowedDiscount) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Maximum allowed discount is "
                            + maximumDiscountPercentage
                            + "% (Rs. "
                            + maximumAllowedDiscount + ")!"
            );

            return "redirect:/sales/new";
        }

        // Create one bill
        Sale sale = new Sale();

        sale.setBillNumber(
                "BILL-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase()
        );

        sale.setSubtotal(subtotal);
        sale.setDiscount(discount);
        sale.setTotalAmount(subtotal - discount);
        sale.setPaymentMethod(paymentMethod);

        saleService.saveSale(sale);

        // Save registered products and update stock
        for (Map.Entry<Long, Integer> entry :
                combinedQuantities.entrySet()) {

            Product product = registeredProducts.get(entry.getKey());
            int quantity = entry.getValue();

            SaleItem item = new SaleItem();

            item.setSale(sale);
            item.setProduct(product);
            item.setItemName(product.getProductName());
            item.setWarranty(product.getWarranty());
            item.setQuantity(quantity);
            item.setSellingPrice(product.getSellingPrice());
            item.setTotalPrice(
                    product.getSellingPrice() * quantity);
            item.setBuyingPrice(product.getBuyingPrice());

            saleItemService.saveSaleItem(item);

            // Deduct stock and record sales history
            stockHistoryService.deductStockForSale(
                    product.getId(),
                    quantity,
                    sale.getBillNumber(),
                    authentication.getName()
            );
        }

        // Save the unregistered Quick Sale item
        if (hasQuickSale) {

            SaleItem quickItem = new SaleItem();

            quickItem.setSale(sale);
            quickItem.setProduct(null);
            quickItem.setItemName(quickItemName.trim());
            quickItem.setWarranty(
                    quickItemWarranty == null
                            || quickItemWarranty.isBlank()
                            ? "No warranty"
                            : quickItemWarranty.trim()
            );

            quickItem.setQuantity(quickItemQuantity);
            quickItem.setBuyingPrice(quickItemBuyingPrice);
            quickItem.setSellingPrice(quickItemSellingPrice);

            quickItem.setTotalPrice(
                    quickItemSellingPrice * quickItemQuantity);

            saleItemService.saveSaleItem(quickItem);
        }

        redirectAttributes.addFlashAttribute(
                "success", "Sale completed successfully!");

        return "redirect:/sales";
    }


    @GetMapping("/view/{id}")
    public String viewSale(@PathVariable Long id, Model model) {

        Sale sale = saleService.getSaleById(id);

        model.addAttribute(
                "shopSettings",
                shopSettingsService.getSettings()
        );

        model.addAttribute("sale", sale);
        model.addAttribute(
                "items",
                saleItemService.getItemsBySaleId(id)
        );


        return "sale-details";
    }
    @GetMapping("/thermal/{id}")
    public String viewThermalBill(@PathVariable Long id, Model model) {

        Sale sale = saleService.getSaleById(id);

        model.addAttribute("sale", sale);

        model.addAttribute(
                "items",
                saleItemService.getItemsBySaleId(id)
        );
        model.addAttribute(
                "shopSettings",
                shopSettingsService.getSettings()
        );

        return "thermal-bill";
    }
}
