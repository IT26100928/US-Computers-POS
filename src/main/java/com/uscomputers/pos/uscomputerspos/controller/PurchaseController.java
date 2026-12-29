package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Purchase;
import com.uscomputers.pos.uscomputerspos.service.PurchaseService;
import com.uscomputers.pos.uscomputerspos.service.ProductService;
import com.uscomputers.pos.uscomputerspos.service.SupplierService;
import com.uscomputers.pos.uscomputerspos.entity.Product;
import com.uscomputers.pos.uscomputerspos.entity.Supplier;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@Controller
@RequestMapping("/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;
    private final ProductService productService;
    private final SupplierService supplierService;

    public PurchaseController(
            PurchaseService purchaseService,
            ProductService productService,
            SupplierService supplierService) {

        this.purchaseService = purchaseService;
        this.productService = productService;
        this.supplierService = supplierService;
    }


    @GetMapping
    public String getAllPurchases(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Integer minQuantity,
            @RequestParam(required = false) Integer maxQuantity,
            Model model) {

        List<Purchase> purchases = purchaseService.getAllPurchases();

        // Filter by supplier
        if (supplierId != null) {
            purchases = purchases.stream()
                    .filter(p -> p.getSupplier() != null
                            && supplierId.equals(p.getSupplier().getId()))
                    .toList();
        }

        // Filter by product
        if (productId != null) {
            purchases = purchases.stream()
                    .filter(p -> p.getProduct() != null
                            && productId.equals(p.getProduct().getId()))
                    .toList();
        }

        // Filter by purchase date
        if (date != null) {
            purchases = purchases.stream()
                    .filter(p -> p.getPurchaseDate() != null
                            && p.getPurchaseDate().toLocalDate().equals(date))
                    .toList();
        }

        // Filter by minimum quantity
        if (minQuantity != null) {
            purchases = purchases.stream()
                    .filter(p -> p.getQuantity() >= minQuantity)
                    .toList();
        }

        // Filter by maximum quantity
        if (maxQuantity != null) {
            purchases = purchases.stream()
                    .filter(p -> p.getQuantity() <= maxQuantity)
                    .toList();
        }

        model.addAttribute("purchases", purchases);

        // Dropdown data
        model.addAttribute("suppliers", supplierService.getAllSuppliers());
        model.addAttribute("products", productService.getAllProducts());

        // Preserve selected filters
        model.addAttribute("selectedSupplier", supplierId);
        model.addAttribute("selectedProduct", productId);
        model.addAttribute("selectedDate", date);
        model.addAttribute("minQuantity", minQuantity);
        model.addAttribute("maxQuantity", maxQuantity);

        return "purchases";
    }


    @GetMapping("/new")
    public String showPurchaseForm(Model model) {
        model.addAttribute("purchase", new Purchase());
        model.addAttribute("suppliers", supplierService.getAllSuppliers());
        model.addAttribute("products", productService.getAllProducts());

        return "add-purchase";
    }
    @PostMapping("/save")
    @Transactional
    public String savePurchase(
            @RequestParam Long supplierId,
            @RequestParam Long productId,
            @RequestParam int quantity,
            @RequestParam double buyingPrice,
            @RequestParam(required = false) String invoiceNumber,
            RedirectAttributes redirectAttributes) {

        if (quantity <= 0 || buyingPrice <= 0) {
            redirectAttributes.addFlashAttribute(
                    "error", "Quantity and buying price must be greater than zero."
            );
            return "redirect:/purchases/new";
        }

        Supplier supplier = supplierService.getSupplierById(supplierId);
        Product product = productService.getProductById(productId);

        product.setStockQuantity(product.getStockQuantity() + quantity);
        productService.updateProduct(product);

        Purchase purchase = new Purchase();
        purchase.setSupplier(supplier);
        purchase.setProduct(product);
        purchase.setQuantity(quantity);
        purchase.setBuyingPrice(buyingPrice);
        purchase.setTotalAmount(quantity * buyingPrice);
        purchase.setInvoiceNumber(invoiceNumber);

        purchaseService.savePurchase(purchase);

        redirectAttributes.addFlashAttribute(
                "success", "Purchase saved successfully!"
        );

        return "redirect:/purchases";
    }
}