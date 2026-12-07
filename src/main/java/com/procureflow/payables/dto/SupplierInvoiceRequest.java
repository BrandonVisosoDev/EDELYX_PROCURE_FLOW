package com.procureflow.payables.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SupplierInvoiceRequest(
    @NotBlank @Size(max = 100) String invoiceNumber,
    @NotNull @Positive Long supplierId,
    @NotNull @Positive Long purchaseOrderId,
    @NotNull LocalDate issueDate,
    @NotNull LocalDate dueDate,
    @NotEmpty List<@Valid InvoiceLineRequest> lines) {
}
