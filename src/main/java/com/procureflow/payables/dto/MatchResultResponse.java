package com.procureflow.payables.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.procureflow.enums.MatchStatus;

public record MatchResultResponse(
    Long id,
    MatchStatus status,
    BigDecimal differenceAmount,
    String details,
    LocalDateTime checkedAt) {
}
