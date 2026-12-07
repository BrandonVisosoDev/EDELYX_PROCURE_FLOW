package com.procureflow.purchasing.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.procureflow.purchasing.dto.ApprovalDecisionRequest;
import com.procureflow.purchasing.dto.PurchaseOrderRequest;
import com.procureflow.purchasing.dto.PurchaseOrderResponse;
import com.procureflow.purchasing.dto.RejectionRequest;
import com.procureflow.purchasing.api.PurchaseOrderApi;
import com.procureflow.purchasing.api.PurchaseOrderSummary;
import com.procureflow.purchasing.service.PurchaseOrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Tag(name = "Órdenes de compra", description = "Creación, envío y aprobación de órdenes")
@RestController
@Validated
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

  private final PurchaseOrderService purchaseOrderService;
  private final PurchaseOrderApi purchaseOrderApi;

  public PurchaseOrderController(
      PurchaseOrderService purchaseOrderService,
      PurchaseOrderApi purchaseOrderApi) {
    this.purchaseOrderService = purchaseOrderService;
    this.purchaseOrderApi = purchaseOrderApi;
  }

  @Operation(summary = "Consultar órdenes aprobadas disponibles para facturar")
  @PreAuthorize("hasAnyRole('TREASURY', 'ADMIN')")
  @GetMapping("/approved")
  public ResponseEntity<Page<PurchaseOrderSummary>> findApproved(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "100") @Min(1) @Max(100) int size) {
    return ResponseEntity.ok(purchaseOrderApi.findApprovedPurchaseOrders(
        PageRequest.of(page, size)));
  }

  @Operation(summary = "Consultar órdenes visibles para el usuario")
  @GetMapping
  public ResponseEntity<Page<PurchaseOrderResponse>> findAll(
      Authentication authentication,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
    Pageable pageable = PageRequest.of(page, size);
    return ResponseEntity.ok(purchaseOrderService.findAll(authentication.getName(), pageable));
  }

  @Operation(summary = "Consultar una orden")
  @GetMapping("/{id}")
  public ResponseEntity<PurchaseOrderResponse> findById(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(purchaseOrderService.findById(id, authentication.getName()));
  }

  @Operation(summary = "Crear un borrador")
  @ApiResponse(responseCode = "201", description = "Borrador creado")
  @PreAuthorize("hasRole('REQUESTER')")
  @PostMapping
  public ResponseEntity<PurchaseOrderResponse> create(
      @Valid @RequestBody PurchaseOrderRequest request,
      Authentication authentication) {
    PurchaseOrderResponse response = purchaseOrderService.create(authentication.getName(), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Operation(summary = "Editar un borrador propio")
  @PreAuthorize("hasRole('REQUESTER')")
  @PutMapping("/{id}")
  public ResponseEntity<PurchaseOrderResponse> update(
      @PathVariable Long id,
      @Valid @RequestBody PurchaseOrderRequest request,
      Authentication authentication) {
    return ResponseEntity.ok(
        purchaseOrderService.update(id, authentication.getName(), request));
  }

  @Operation(summary = "Enviar un borrador a aprobación")
  @PreAuthorize("hasRole('REQUESTER')")
  @PostMapping("/{id}/submit")
  public ResponseEntity<PurchaseOrderResponse> submit(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(purchaseOrderService.submit(id, authentication.getName()));
  }

  @Operation(summary = "Aprobar una orden pendiente")
  @PreAuthorize("hasAnyRole('APPROVER', 'ADMIN')")
  @PostMapping("/{id}/approve")
  public ResponseEntity<PurchaseOrderResponse> approve(
      @PathVariable Long id,
      @Valid @RequestBody(required = false) ApprovalDecisionRequest request,
      Authentication authentication) {
    return ResponseEntity.ok(
        purchaseOrderService.approve(id, authentication.getName(), request));
  }

  @Operation(summary = "Rechazar una orden pendiente")
  @PreAuthorize("hasAnyRole('APPROVER', 'ADMIN')")
  @PostMapping("/{id}/reject")
  public ResponseEntity<PurchaseOrderResponse> reject(
      @PathVariable Long id,
      @Valid @RequestBody RejectionRequest request,
      Authentication authentication) {
    return ResponseEntity.ok(
        purchaseOrderService.reject(id, authentication.getName(), request));
  }

  @Operation(summary = "Cancelar una orden propia en borrador o pendiente")
  @PreAuthorize("hasRole('REQUESTER')")
  @PostMapping("/{id}/cancel")
  public ResponseEntity<PurchaseOrderResponse> cancel(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(purchaseOrderService.cancel(id, authentication.getName()));
  }
}
