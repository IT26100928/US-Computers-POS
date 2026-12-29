
package com.uscomputers.pos.uscomputerspos.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "sale_items")
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = true)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    // Registered product is optional for Quick Sale
    @ManyToOne(optional = true)
    @JoinColumn(name = "product_id", nullable = true)
    private Product product;

    // Store item details even when there is no registered product
    @Column(length = 200)
    private String itemName;

    @Column(length = 100)
    private String warranty;

    private double buyingPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private double sellingPrice;

    @Column(nullable = false)
    private double totalPrice;

    public SaleItem() {
    }

    public Long getId() {
        return id;
    }

    public Sale getSale() {
        return sale;
    }

    public void setSale(Sale sale) {
        this.sale = sale;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getWarranty() {
        if (warranty != null && !warranty.isBlank()) {
            return warranty;
        }

        return product != null ? product.getWarranty() : "No warranty";
    }

    public void setWarranty(String warranty) {
        this.warranty = warranty;
    }

    public String getDisplayProductName() {
        if (itemName != null && !itemName.isBlank()) {
            return itemName;
        }

        return product != null
                ? product.getProductName()
                : "Quick Sale Item";
    }

    public double getBuyingPrice() {
        return buyingPrice;
    }

    public void setBuyingPrice(double buyingPrice) {
        this.buyingPrice = buyingPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }
}
