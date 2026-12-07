package com.procureflow.purchasing.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PurchaseOrderRequest(
    @NotNull @Positive Long supplierId,
    @NotBlank @Size(max = 500) String description,
    @NotEmpty List<@Valid PurchaseOrderLineRequest> lines) {
}
