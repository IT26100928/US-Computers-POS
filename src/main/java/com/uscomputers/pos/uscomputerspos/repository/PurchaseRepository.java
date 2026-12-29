package com.uscomputers.pos.uscomputerspos.repository;

import com.uscomputers.pos.uscomputerspos.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    List<Purchase> findAllByOrderByPurchaseDateDesc();

    List<Purchase> findBySupplierIdOrderByPurchaseDateDesc(Long supplierId);

    List<Purchase> findByProductIdOrderByPurchaseDateDesc(Long productId);
}