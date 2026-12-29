
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Product;
import com.uscomputers.pos.uscomputerspos.entity.StockHistory;

import com.uscomputers.pos.uscomputerspos.repository.ProductRepository;
import com.uscomputers.pos.uscomputerspos.repository.StockHistoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockHistoryService {

    private final StockHistoryRepository stockHistoryRepository;
    private final ProductRepository productRepository;

    public StockHistoryService(
            StockHistoryRepository stockHistoryRepository,
            ProductRepository productRepository) {

        this.stockHistoryRepository = stockHistoryRepository;
        this.productRepository = productRepository;
    }

    // Adjust stock and save audit history together
    @Transactional
    public StockHistory adjustStock(
            Long productId,
            String adjustmentType,
            int quantity,
            String reason,
            String username) {

        if (productId == null) {
            throw new RuntimeException("Product is required!");
        }

        if (quantity <= 0) {
            throw new RuntimeException(
                    "Quantity must be greater than zero!"
            );
        }

        if (adjustmentType == null
                || (!adjustmentType.equals("ADD")
                && !adjustmentType.equals("REMOVE"))) {

            throw new RuntimeException(
                    "Invalid adjustment type!"
            );
        }

        if (reason == null || reason.isBlank()) {
            throw new RuntimeException(
                    "Adjustment reason is required!"
            );
        }

        if (username == null || username.isBlank()) {
            throw new RuntimeException(
                    "Username is required!"
            );
        }

        // Lock product row before changing stock
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new RuntimeException("Product not found!")
                );

        int previousQuantity = product.getStockQuantity();
        int newQuantity;

        if (previousQuantity < 0) {
            throw new RuntimeException(
                    "Existing product stock is invalid!"
            );
        }

        if (adjustmentType.equals("ADD")) {

            try {
                newQuantity = Math.addExact(
                        previousQuantity,
                        quantity
                );
            } catch (ArithmeticException e) {
                throw new RuntimeException(
                        "Stock quantity is too large!"
                );
            }

        } else {

            if (quantity > previousQuantity) {
                throw new RuntimeException(
                        "Insufficient stock!"
                );
            }

            newQuantity = previousQuantity - quantity;
        }

        // Update product stock directly
        product.setStockQuantity(newQuantity);
        productRepository.save(product);

        // Create stock audit record
        StockHistory history = new StockHistory();

        history.setProduct(product);
        history.setPreviousQuantity(previousQuantity);
        history.setChangedQuantity(quantity);
        history.setNewQuantity(newQuantity);
        history.setAdjustmentType(adjustmentType);
        history.setReason(reason.trim());
        history.setUsername(username.trim());

        return stockHistoryRepository.save(history);
    }

    // Save stock history
    public StockHistory saveStockHistory(StockHistory history) {
        return stockHistoryRepository.save(history);
    }

    // Get all stock history
    public List<StockHistory> getAllStockHistory() {
        return stockHistoryRepository.findAll();
    }

    // Get stock history for a product
    public List<StockHistory> getProductStockHistory(Long productId) {

        return stockHistoryRepository
                .findByProductIdOrderByCreatedAtDesc(productId);
    }

    // Record stock deduction caused by a completed sale
    @Transactional
    public StockHistory deductStockForSale(
            Long productId,
            int quantity,
            String billNumber,
            String username) {

        if (productId == null || quantity <= 0) {
            throw new RuntimeException("Invalid sale stock deduction!");
        }

        if (billNumber == null || billNumber.isBlank()
                || username == null || username.isBlank()) {
            throw new RuntimeException("Sale audit information is missing!");
        }

        // Lock product row before changing stock
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new RuntimeException("Product not found!")
                );

        int previousQuantity = product.getStockQuantity();

        if (previousQuantity < quantity) {
            throw new RuntimeException(
                    "Insufficient stock for " + product.getProductName()
            );
        }

        int newQuantity = previousQuantity - quantity;

        // Update product quantity
        product.setStockQuantity(newQuantity);
        productRepository.save(product);

        // Create sales stock history
        StockHistory history = new StockHistory();

        history.setProduct(product);
        history.setPreviousQuantity(previousQuantity);
        history.setChangedQuantity(quantity);
        history.setNewQuantity(newQuantity);

        history.setAdjustmentType("SALE");
        history.setReason("Sale completed - Bill: " + billNumber);
        history.setUsername(username);

        return stockHistoryRepository.save(history);
    }

    // Restore stock when a registered product is returned
    @Transactional
    public StockHistory restoreStockForReturn(
            Long productId,
            int quantity,
            String billNumber,
            String username) {

        if (productId == null || quantity <= 0) {
            throw new RuntimeException("Invalid stock restoration request!");
        }

        if (username == null || username.isBlank()) {
            throw new RuntimeException("Username is required!");
        }

        // Lock product before updating stock
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new RuntimeException("Product not found!")
                );

        int previousQuantity = product.getStockQuantity();
        int newQuantity;

        try {
            newQuantity = Math.addExact(previousQuantity, quantity);
        } catch (ArithmeticException e) {
            throw new RuntimeException("Stock quantity is too large!");
        }

        // Restore product stock
        product.setStockQuantity(newQuantity);
        productRepository.save(product);

        // Record return in stock history
        StockHistory history = new StockHistory();

        history.setProduct(product);
        history.setPreviousQuantity(previousQuantity);
        history.setChangedQuantity(quantity);
        history.setNewQuantity(newQuantity);
        history.setAdjustmentType("RETURN");
        history.setReason("Sales return - Bill: " + billNumber);
        history.setUsername(username);

        return stockHistoryRepository.save(history);
    }


}
