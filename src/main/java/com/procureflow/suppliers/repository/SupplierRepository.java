package com.procureflow.suppliers.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.suppliers.entity.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

  boolean existsByTaxId(String taxId);

}
