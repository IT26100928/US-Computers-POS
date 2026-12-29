package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Product;
import com.uscomputers.pos.uscomputerspos.repository.ProductRepository;
import java.util.List;
import java.util.Comparator;
import java.util.Collections;

import org.springframework.stereotype.Service;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import com.uscomputers.pos.uscomputerspos.repository.SaleItemRepository;
import com.uscomputers.pos.uscomputerspos.repository.StockHistoryRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final SaleItemRepository saleItemRepository;
    private final StockHistoryRepository stockHistoryRepository;

    public ProductService(
            ProductRepository productRepository,
            SaleItemRepository saleItemRepository,
            StockHistoryRepository stockHistoryRepository) {

        this.productRepository = productRepository;
        this.saleItemRepository = saleItemRepository;
        this.stockHistoryRepository = stockHistoryRepository;
    }

    // Add new product
    public Product saveProduct(Product product) {

        if (product.getProductCode() == null
                || product.getProductCode().isBlank()) {
            throw new RuntimeException("Product code is required!");
        }

        if (product.getProductName() == null
                || product.getProductName().isBlank()) {
            throw new RuntimeException("Product name is required!");
        }

        product.setProductCode(product.getProductCode().trim());
        product.setProductName(product.getProductName().trim());

        if (productRepository.existsByProductCode(
                product.getProductCode())) {
            throw new RuntimeException("Product code already exists!");
        }

        validateProductPricesAndStock(product);

        return productRepository.save(product);
    }

    // Get all products
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // Find product by ID
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Product not found!"));
    }
    public List<Product> searchProducts(String keyword) {

        List<Product> nameResults =
                productRepository.findByProductNameContainingIgnoreCase(keyword);

        Optional<Product> codeResults =
                productRepository.findByProductCode(keyword);

        return java.util.stream.Stream.concat(
                nameResults.stream(),
                codeResults.stream()
        ).distinct().toList();
    }

    // Delete product
    // Safely delete unused products
    @Transactional
    public void deleteProduct(Long id) {

        if (id == null) {
            throw new RuntimeException("Invalid product ID!");
        }

        Product product = getProductById(id);

        // Prevent deleting products with available stock
        if (product.getStockQuantity() > 0) {
            throw new RuntimeException(
                    "Cannot delete a product with available stock!"
            );
        }

        // Protect historical sales records
        if (saleItemRepository.existsByProductId(id)) {
            throw new RuntimeException(
                    "Cannot delete this product because it has sales history!"
            );
        }

        // Protect historical inventory records
        if (stockHistoryRepository.existsByProductId(id)) {
            throw new RuntimeException(
                    "Cannot delete this product because it has stock history!"
            );
        }

        productRepository.delete(product);
    }


    // Update existing product
    public Product updateProduct(Product product) {

        Product existingProduct = getProductById(product.getId());

        if (product.getProductCode() == null
                || product.getProductCode().isBlank()) {
            throw new RuntimeException("Product code is required!");
        }

        if (product.getProductName() == null
                || product.getProductName().isBlank()) {
            throw new RuntimeException("Product name is required!");
        }

        product.setProductCode(product.getProductCode().trim());
        product.setProductName(product.getProductName().trim());

        // Check duplicate product code
        Product duplicate = productRepository
                .findByProductCode(product.getProductCode())
                .orElse(null);

        if (duplicate != null
                && !duplicate.getId().equals(product.getId())) {
            throw new RuntimeException("Product code already exists!");
        }

        validateProductPricesAndStock(product);

        existingProduct.setProductCode(product.getProductCode());
        existingProduct.setProductName(product.getProductName());
        existingProduct.setCategory(product.getCategory());
        existingProduct.setBrand(product.getBrand());
        existingProduct.setBuyingPrice(product.getBuyingPrice());
        existingProduct.setSellingPrice(product.getSellingPrice());
        existingProduct.setMinimumStock(product.getMinimumStock());
        existingProduct.setWarranty(product.getWarranty());

        // IMPORTANT:
        // Do not update stockQuantity here.
        // Stock must be changed through Stock Management.

        return productRepository.save(existingProduct);
    }
    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts();
    }
    // Get products by category
    public List<Product> getProductsByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category);
    }
    // Sort products
    public List<Product> sortProducts(String sortBy) {

        List<Product> products = getAllProducts();

        switch (sortBy) {

            case "name":
                products.sort(Comparator.comparing(
                        Product::getProductName,
                        String.CASE_INSENSITIVE_ORDER));
                break;

            case "buying-low":
                products.sort(Comparator.comparingDouble(Product::getBuyingPrice));
                break;

            case "buying-high":
                products.sort(Comparator.comparingDouble(Product::getBuyingPrice).reversed());
                break;

            case "selling-low":
                products.sort(Comparator.comparingDouble(Product::getSellingPrice));
                break;

            case "selling-high":
                products.sort(Comparator.comparingDouble(Product::getSellingPrice).reversed());
                break;

            case "stock-low":
                products.sort(Comparator.comparingInt(Product::getStockQuantity));
                break;

            default:
                break;
        }

        return products;
    }
    // Sort filtered products
    public List<Product> sortProducts(List<Product> products, String sortBy) {

        switch (sortBy) {

            case "name":
                products.sort(Comparator.comparing(
                        Product::getProductName,
                        String.CASE_INSENSITIVE_ORDER));
                break;

            case "buying-low":
                products.sort(Comparator.comparingDouble(Product::getBuyingPrice));
                break;

            case "buying-high":
                products.sort(Comparator.comparingDouble(Product::getBuyingPrice).reversed());
                break;

            case "selling-low":
                products.sort(Comparator.comparingDouble(Product::getSellingPrice));
                break;

            case "selling-high":
                products.sort(Comparator.comparingDouble(Product::getSellingPrice).reversed());
                break;

            case "stock-low":
                products.sort(Comparator.comparingInt(Product::getStockQuantity));
                break;
        }

        return products;
    }
    // Get total number of products
    public long getTotalProducts() {
        return productRepository.count();
    }
    // Get total stock quantity
    public int getTotalStockQuantity() {
        return getAllProducts().stream()
                .mapToInt(Product::getStockQuantity)
                .sum();
    }
    // Calculate total inventory value
    public double getTotalInventoryValue() {
        return getAllProducts().stream()
                .mapToDouble(product ->
                        product.getBuyingPrice() * product.getStockQuantity())
                .sum();
    }
    // Validate product prices and stock
    private void validateProductPricesAndStock(Product product) {

        if (!Double.isFinite(product.getBuyingPrice())
                || !Double.isFinite(product.getSellingPrice())) {
            throw new RuntimeException("Invalid product price!");
        }

        if (product.getBuyingPrice() < 0
                || product.getSellingPrice() < 0) {
            throw new RuntimeException("Prices cannot be negative!");
        }

        if (product.getSellingPrice() < product.getBuyingPrice()) {
            throw new RuntimeException(
                    "Selling price cannot be less than buying price!"
            );
        }

        if (product.getStockQuantity() < 0
                || product.getMinimumStock() < 0) {
            throw new RuntimeException(
                    "Stock quantities cannot be negative!"
            );
        }
    }
    // Safely deduct stock when completing a sale
    @Transactional
    public void deductStock(Long productId, int quantity) {

        if (productId == null || quantity <= 0) {
            throw new RuntimeException("Invalid stock deduction request!");
        }

        int updatedRows = productRepository.deductStockIfAvailable(
                productId,
                quantity
        );

        if (updatedRows != 1) {
            throw new RuntimeException(
                    "Insufficient stock or product not found!"
            );
        }
    }

}
