package com.procureflow.purchasing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.procureflow.enums.PurchaseOrderStatus;

public record PurchaseOrderResponse(
    Long id,
    String number,
    Long supplierId,
    Long requesterId,
    Long departmentId,
    String description,
    BigDecimal totalAmount,
    PurchaseOrderStatus status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    List<PurchaseOrderLineResponse> lines,
    List<ApprovalStepResponse> approvalSteps) {
}
