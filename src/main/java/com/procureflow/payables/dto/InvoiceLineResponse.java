package com.procureflow.payables.dto;

import java.math.BigDecimal;

public record InvoiceLineResponse(
    Long id,
    String description,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal) {
}
