package com.procureflow.purchasing.api;

import java.math.BigDecimal;

import com.procureflow.enums.PurchaseOrderStatus;

public record PurchaseOrderSummary(
    Long id,
    Long supplierId,
    BigDecimal totalAmount,
    PurchaseOrderStatus status) {
}
