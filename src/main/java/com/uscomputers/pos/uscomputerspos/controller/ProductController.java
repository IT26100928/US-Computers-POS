
package com.uscomputers.pos.uscomputerspos.controller;

import java.util.List;

import com.uscomputers.pos.uscomputerspos.entity.Product;
import com.uscomputers.pos.uscomputerspos.service.ProductService;
import com.uscomputers.pos.uscomputerspos.service.CategoryService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

@Controller
@RequestMapping("/products")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'CASHIER')")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;

    public ProductController(
            ProductService productService,
            CategoryService categoryService) {

        this.productService = productService;
        this.categoryService = categoryService;
    }


    @GetMapping
    public String listProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) Double minBuyingPrice,
            @RequestParam(required = false) Double maxBuyingPrice,
            @RequestParam(required = false) Double minSellingPrice,
            @RequestParam(required = false) Double maxSellingPrice,
            Model model,
            Authentication authentication) {

        List<Product> products;
        boolean canManageProducts = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                                || authority.getAuthority().equals("ROLE_ADMIN")
                );

        model.addAttribute("canManageProducts", canManageProducts);

        // Search by category and keyword
        if (category != null && !category.isBlank()) {

            products = productService.getProductsByCategory(category);

            if (keyword != null && !keyword.isBlank()) {
                String search = keyword.trim().toLowerCase();

                products = products.stream()
                        .filter(p ->
                                p.getProductName().toLowerCase().contains(search)
                                        || p.getProductCode().equalsIgnoreCase(search))
                        .toList();
            }

        } else if (keyword != null && !keyword.isBlank()) {

            products = productService.searchProducts(keyword.trim());

        } else {

            products = productService.getAllProducts();
        }

        // Filter by minimum buying price
        if (minBuyingPrice != null) {
            Double finalMinBuyingPrice = minBuyingPrice;
            products = products.stream()
                    .filter(p -> p.getBuyingPrice() >= finalMinBuyingPrice)
                    .toList();
        }

        // Filter by maximum buying price
        if (maxBuyingPrice != null) {
            Double finalMaxBuyingPrice = maxBuyingPrice;
            products = products.stream()
                    .filter(p -> p.getBuyingPrice() <= finalMaxBuyingPrice)
                    .toList();
        }

        // Filter by minimum selling price
        if (minSellingPrice != null) {
            products = products.stream()
                    .filter(p -> p.getSellingPrice() >= minSellingPrice)
                    .toList();
        }

        // Filter by maximum selling price
        if (maxSellingPrice != null) {
            products = products.stream()
                    .filter(p -> p.getSellingPrice() <= maxSellingPrice)
                    .toList();
        }

        // Apply sorting
        if (sortBy != null && !sortBy.isBlank()) {
            products = productService.sortProducts(products, sortBy);
        }

        // Send information to HTML
        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("selectedSort", sortBy);

        model.addAttribute("minBuyingPrice", minBuyingPrice);
        model.addAttribute("maxBuyingPrice", maxBuyingPrice);
        model.addAttribute("minSellingPrice", minSellingPrice);
        model.addAttribute("maxSellingPrice", maxSellingPrice);
        // Cashiers cannot use buying-price filters or sorting
        if (!canManageProducts) {
            minBuyingPrice = null;
            maxBuyingPrice = null;

            if ("buying-low".equals(sortBy)
                    || "buying-high".equals(sortBy)) {
                sortBy = null;
            }
        }

        return "products";
    }


    @GetMapping("/new")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public String showAddProductForm(Model model) {

        model.addAttribute("product", new Product());
        model.addAttribute("categories",
                categoryService.getAllCategories());

        return "add-product";
    }

    @PostMapping("/save")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public String saveProduct(@ModelAttribute Product product) {

        if (product.getId() == null) {
            productService.saveProduct(product);
        } else {
            productService.updateProduct(product);
        }

        return "redirect:/products";
    }

    @PostMapping("/delete/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public String deleteProduct(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            productService.deleteProduct(id);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Product deleted successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to delete this product. It may be used in existing records."
            );
        }

        return "redirect:/products";
    }

    @GetMapping("/edit/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public String showEditProductForm(
            @PathVariable Long id,
            Model model) {

        Product product = productService.getProductById(id);

        model.addAttribute("product", product);
        model.addAttribute("categories",
                categoryService.getAllCategories());

        return "add-product";
    }

    @GetMapping("/low-stock")
    public String lowStockProducts(Model model) {

        model.addAttribute("products",
                productService.getLowStockProducts());

        return "low-stock";
    }
}
