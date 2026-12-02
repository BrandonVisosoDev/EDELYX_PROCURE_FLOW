package com.procureflow.suppliers.dto;

import java.time.LocalDateTime;

import com.procureflow.enums.SupplierStatus;

public record SupplierResponse(

    Long id,
    String name,
    String taxId,
    String email,
    String phone,
    Integer paymentTermsDays,
    SupplierStatus status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {
}
