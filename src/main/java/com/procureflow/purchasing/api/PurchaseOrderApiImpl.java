package com.procureflow.purchasing.api;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.purchasing.exception.PurchaseOrderNotFoundException;
import com.procureflow.purchasing.repository.PurchaseOrderRepository;

@Service
public class PurchaseOrderApiImpl implements PurchaseOrderApi {

  private final PurchaseOrderRepository purchaseOrderRepository;

  public PurchaseOrderApiImpl(PurchaseOrderRepository purchaseOrderRepository) {
    this.purchaseOrderRepository = purchaseOrderRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public PurchaseOrderSummary getPurchaseOrder(Long id) {
    return purchaseOrderRepository.findById(id)
        .map(order -> new PurchaseOrderSummary(
            order.getId(),
            order.getSupplierId(),
            order.getTotalAmount(),
            order.getStatus()))
        .orElseThrow(() -> new PurchaseOrderNotFoundException(id));
  }

  @Override
  @Transactional(readOnly = true)
  public Page<PurchaseOrderSummary> findApprovedPurchaseOrders(Pageable pageable) {
    return purchaseOrderRepository.findByStatus(
        com.procureflow.enums.PurchaseOrderStatus.APPROVED, pageable)
        .map(order -> new PurchaseOrderSummary(
            order.getId(),
            order.getSupplierId(),
            order.getTotalAmount(),
            order.getStatus()));
  }
}
