package com.procureflow.payables.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.procureflow.enums.InvoiceStatus;

public record SupplierInvoiceResponse(
    Long id,
    String invoiceNumber,
    Long supplierId,
    Long purchaseOrderId,
    LocalDate issueDate,
    LocalDate dueDate,
    BigDecimal totalAmount,
    BigDecimal paidAmount,
    BigDecimal outstandingAmount,
    InvoiceStatus status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<InvoiceLineResponse> lines,
    List<MatchResultResponse> matchResults,
    List<PaymentResponse> payments) {
}
