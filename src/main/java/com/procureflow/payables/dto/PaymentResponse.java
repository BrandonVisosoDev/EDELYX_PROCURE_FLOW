package com.procureflow.payables.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.procureflow.enums.PaymentMethod;
import com.procureflow.enums.PaymentStatus;

public record PaymentResponse(
    Long id,
    Long invoiceId,
    BigDecimal amount,
    LocalDate paymentDate,
    PaymentMethod method,
    String reference,
    PaymentStatus status,
    Long registeredById) {
}
