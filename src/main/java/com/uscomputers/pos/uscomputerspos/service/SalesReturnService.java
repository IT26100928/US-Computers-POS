
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.*;
import com.uscomputers.pos.uscomputerspos.repository.SalesReturnRepository;
import com.uscomputers.pos.uscomputerspos.repository.SaleItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.List;

@Service
public class SalesReturnService {

    private final SalesReturnRepository salesReturnRepository;
    private final SaleItemRepository saleItemRepository;
    private final StockHistoryService stockHistoryService;

    public SalesReturnService(
            SalesReturnRepository salesReturnRepository,
            SaleItemRepository saleItemRepository,
            StockHistoryService stockHistoryService) {

        this.salesReturnRepository = salesReturnRepository;
        this.saleItemRepository = saleItemRepository;
        this.stockHistoryService = stockHistoryService;
    }

    // Get all returns
    public List<SalesReturn> getAllReturns() {
        return salesReturnRepository.findAll();
    }

    // Get returns by sale
    public List<SalesReturn> getReturnsBySaleId(Long saleId) {
        return salesReturnRepository.findBySaleId(saleId);
    }

    // Process product return
    @Transactional
    public SalesReturn processReturn(
            SaleItem requestedSaleItem,
            int quantity,
            String reason,
            String username) {

        if (requestedSaleItem == null
                || requestedSaleItem.getId() == null) {
            throw new RuntimeException("Invalid sale item!");
        }

        if (quantity <= 0) {
            throw new RuntimeException(
                    "Return quantity must be greater than zero!"
            );
        }

        if (reason == null || reason.isBlank()) {
            throw new RuntimeException(
                    "Return reason is required!"
            );
        }

        if (reason.trim().length() > 255) {
            throw new RuntimeException(
                    "Return reason is too long!"
            );
        }

        if (username == null || username.isBlank()) {
            throw new RuntimeException(
                    "Username is required!"
            );
        }

        // Lock sale item to prevent simultaneous duplicate returns
        SaleItem saleItem = saleItemRepository
                .findByIdForUpdate(requestedSaleItem.getId())
                .orElseThrow(() ->
                        new RuntimeException("Sale item not found!")
                );

        // Calculate previously returned quantity
        List<SalesReturn> previousReturns =
                salesReturnRepository.findBySaleItem(saleItem);

        int alreadyReturned = previousReturns.stream()
                .mapToInt(SalesReturn::getQuantity)
                .sum();

        int availableToReturn =
                saleItem.getQuantity() - alreadyReturned;

        if (availableToReturn <= 0 || quantity > availableToReturn) {
            throw new RuntimeException(
                    "Return quantity exceeds the available quantity!"
            );
        }

        // Calculate refund after proportional bill discount
        double refundAmount = calculateRefundAmount(
                saleItem,
                quantity
        );

        if (!Double.isFinite(refundAmount) || refundAmount < 0) {
            throw new RuntimeException(
                    "Invalid refund amount!"
            );
        }

        // Restore stock only for registered products
        Product product = saleItem.getProduct();

        if (product != null) {

            stockHistoryService.restoreStockForReturn(
                    product.getId(),
                    quantity,
                    saleItem.getSale().getBillNumber(),
                    username
            );
        }

        // Create return record
        SalesReturn salesReturn = new SalesReturn();

        salesReturn.setSale(saleItem.getSale());
        salesReturn.setSaleItem(saleItem);
        salesReturn.setQuantity(quantity);
        salesReturn.setRefundAmount(refundAmount);
        salesReturn.setReason(reason.trim());
        salesReturn.setProcessedBy(username);

        return salesReturnRepository.save(salesReturn);
    }

    // Get total returned quantity for an item
    public int getReturnedQuantity(SaleItem saleItem) {

        List<SalesReturn> previousReturns =
                salesReturnRepository.findBySaleItem(saleItem);

        return previousReturns.stream()
                .mapToInt(SalesReturn::getQuantity)
                .sum();
    }
    // Calculate refund after proportional discount allocation
    private double calculateRefundAmount(
            SaleItem saleItem,
            int quantity) {

        Sale sale = saleItem.getSale();

        BigDecimal subtotal =
                BigDecimal.valueOf(sale.getSubtotal());

        BigDecimal totalAmount =
                BigDecimal.valueOf(sale.getTotalAmount());

        BigDecimal sellingPrice =
                BigDecimal.valueOf(saleItem.getSellingPrice());

        if (subtotal.compareTo(BigDecimal.ZERO) <= 0
                || totalAmount.compareTo(BigDecimal.ZERO) < 0
                || totalAmount.compareTo(subtotal) > 0
                || sellingPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Invalid original sale financial information!"
            );
        }

        BigDecimal returnedGrossAmount = sellingPrice.multiply(
                BigDecimal.valueOf(quantity)
        );

        return returnedGrossAmount
                .multiply(totalAmount)
                .divide(subtotal, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
