package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Supplier;
import com.uscomputers.pos.uscomputerspos.repository.SupplierRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    public Supplier saveSupplier(Supplier supplier) {
        return supplierRepository.save(supplier);
    }

    public List<Supplier> getAllSuppliers() {
        return supplierRepository.findAll();
    }

    public Supplier getSupplierById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Supplier not found!"));
    }

    public void deleteSupplier(Long id) {
        supplierRepository.deleteById(id);
    }

    public List<Supplier> searchSuppliers(String keyword) {
        List<Supplier> byName =
                supplierRepository.findBySupplierNameContainingIgnoreCase(keyword);

        List<Supplier> byCompany =
                supplierRepository.findByCompanyNameContainingIgnoreCase(keyword);

        return java.util.stream.Stream.concat(
                byName.stream(),
                byCompany.stream()
        ).distinct().toList();
    }

}