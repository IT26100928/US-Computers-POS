
package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.Product;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    Optional<Product> findByProductCode(String productCode);

    boolean existsByProductCode(String productCode);

    List<Product> findByProductNameContainingIgnoreCase(
            String productName
    );

    List<Product> findByCategoryIgnoreCase(String category);

    // Find products with low stock
    @Query("SELECT p FROM Product p WHERE p.stockQuantity <= p.minimumStock")
    List<Product> findLowStockProducts();

    // Atomically deduct stock only when sufficient stock exists
    @Modifying
    @Query("UPDATE Product p " +
            "SET p.stockQuantity = p.stockQuantity - :quantity " +
            "WHERE p.id = :productId " +
            "AND p.stockQuantity >= :quantity")
    int deductStockIfAvailable(
            @Param("productId") Long productId,
            @Param("quantity") int quantity
    );

    // Lock product when processing stock updates
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :productId")
    Optional<Product> findByIdForUpdate(
            @Param("productId") Long productId
    );
}
