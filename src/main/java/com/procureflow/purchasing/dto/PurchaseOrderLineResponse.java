package com.procureflow.purchasing.dto;

import java.math.BigDecimal;

public record PurchaseOrderLineResponse(
    Long id,
    String description,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal) {
}
