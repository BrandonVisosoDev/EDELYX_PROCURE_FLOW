package com.procureflow.purchasing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record ApprovalLimitRequest(
    @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal maxAmount) {
}
