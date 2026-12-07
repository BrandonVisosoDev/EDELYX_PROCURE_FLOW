package com.procureflow.suppliers.api;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.enums.SupplierStatus;
import com.procureflow.suppliers.repository.SupplierRepository;

@Service
public class SupplierApiImpl implements SupplierApi {

  private final SupplierRepository supplierRepository;

  public SupplierApiImpl(SupplierRepository supplierRepository) {
    this.supplierRepository = supplierRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public boolean isActiveSupplier(Long supplierId) {
    return supplierRepository.findById(supplierId)
        .map(supplier -> supplier.getStatus() == SupplierStatus.ACTIVE)
        .orElse(false);
  }
}
