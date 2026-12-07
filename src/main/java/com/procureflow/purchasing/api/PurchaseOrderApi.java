package com.procureflow.purchasing.api;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderApi {

  PurchaseOrderSummary getPurchaseOrder(Long id);

  Page<PurchaseOrderSummary> findApprovedPurchaseOrders(Pageable pageable);
}
