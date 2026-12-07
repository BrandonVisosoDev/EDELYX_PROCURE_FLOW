package com.procureflow.purchasing.dto;

import java.time.LocalDateTime;

import com.procureflow.enums.ApprovalDecision;

public record ApprovalStepResponse(
    Long id,
    Long approverId,
    ApprovalDecision decision,
    String comment,
    LocalDateTime decidedAt) {
}
