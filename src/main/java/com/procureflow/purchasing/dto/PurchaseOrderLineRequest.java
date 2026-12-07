package com.procureflow.purchasing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PurchaseOrderLineRequest(
    @NotBlank @Size(max = 255) String description,
    @NotNull @Positive Integer quantity,
    @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal unitPrice) {
}
