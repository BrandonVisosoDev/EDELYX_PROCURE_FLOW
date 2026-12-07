package com.procureflow.audit.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.procureflow.audit.dto.AuditEventResponse;
import com.procureflow.audit.service.AuditService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Tag(name = "Auditoría", description = "Historial de operaciones de negocio")
@RestController
@Validated
@RequestMapping("/api/audit-events")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

  private final AuditService auditService;

  public AuditController(AuditService auditService) {
    this.auditService = auditService;
  }

  @Operation(summary = "Consultar eventos de auditoría")
  @GetMapping
  public ResponseEntity<Page<AuditEventResponse>> findAll(
      @RequestParam(required = false) @Size(max = 50) String entityType,
      @RequestParam(required = false) @Min(1) Long entityId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
    Pageable pageable = PageRequest.of(
        page,
        size,
        Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
    return ResponseEntity.ok(auditService.findAll(entityType, entityId, pageable));
  }
}
