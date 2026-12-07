package com.procureflow.purchasing.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.procureflow.enums.Role;
import com.procureflow.purchasing.dto.ApprovalLimitRequest;
import com.procureflow.purchasing.dto.ApprovalLimitResponse;
import com.procureflow.purchasing.service.ApprovalLimitService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Límites de aprobación", description = "Configuración administrativa de límites")
@RestController
@RequestMapping("/api/approval-limits")
@PreAuthorize("hasRole('ADMIN')")
public class ApprovalLimitController {

  private final ApprovalLimitService approvalLimitService;

  public ApprovalLimitController(ApprovalLimitService approvalLimitService) {
    this.approvalLimitService = approvalLimitService;
  }

  @Operation(summary = "Consultar límites por rol")
  @GetMapping
  public ResponseEntity<List<ApprovalLimitResponse>> findAll() {
    return ResponseEntity.ok(approvalLimitService.findAll());
  }

  @Operation(summary = "Crear o actualizar el límite de un rol")
  @PutMapping("/{role}")
  public ResponseEntity<ApprovalLimitResponse> save(
      @PathVariable Role role,
      @Valid @RequestBody ApprovalLimitRequest request) {
    return ResponseEntity.ok(approvalLimitService.save(role, request));
  }
}
