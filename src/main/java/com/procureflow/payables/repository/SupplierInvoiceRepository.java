package com.procureflow.payables.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.procureflow.payables.entity.SupplierInvoice;

public interface SupplierInvoiceRepository extends JpaRepository<SupplierInvoice, Long> {

  boolean existsBySupplierIdAndInvoiceNumber(Long supplierId, String invoiceNumber);

  boolean existsBySupplierIdAndInvoiceNumberAndIdNot(
      Long supplierId,
      String invoiceNumber,
      Long excludedId);

  boolean existsByPurchaseOrderId(Long purchaseOrderId);

  Page<SupplierInvoice> findBySupplierId(Long supplierId, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select invoice from SupplierInvoice invoice where invoice.id = :id")
  Optional<SupplierInvoice> findByIdForUpdate(@Param("id") Long id);
}
