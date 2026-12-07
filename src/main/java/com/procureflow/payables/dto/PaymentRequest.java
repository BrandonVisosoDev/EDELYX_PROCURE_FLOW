package com.procureflow.payables.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.procureflow.enums.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentRequest(
    @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
    @NotNull LocalDate paymentDate,
    @NotNull PaymentMethod method,
    @NotBlank @Size(max = 100) String reference) {
}
