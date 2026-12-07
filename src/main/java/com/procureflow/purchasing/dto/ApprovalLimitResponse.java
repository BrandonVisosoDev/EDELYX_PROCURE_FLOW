package com.procureflow.purchasing.dto;

import java.math.BigDecimal;

import com.procureflow.enums.Role;

public record ApprovalLimitResponse(
    Long id,
    Role role,
    BigDecimal maxAmount) {
}
