package com.procureflow.payables.controller;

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

import com.procureflow.payables.dto.SupplierInvoiceRequest;
import com.procureflow.payables.dto.SupplierInvoiceResponse;
import com.procureflow.payables.service.PayablesService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Tag(name = "Facturas de proveedores", description = "Registro, conciliación y autorización")
@RestController
@Validated
@RequestMapping("/api/invoices")
@PreAuthorize("hasAnyRole('TREASURY', 'ADMIN')")
public class SupplierInvoiceController {

  private final PayablesService payablesService;

  public SupplierInvoiceController(PayablesService payablesService) {
    this.payablesService = payablesService;
  }

  @Operation(summary = "Consultar facturas")
  @GetMapping
  public ResponseEntity<Page<SupplierInvoiceResponse>> findAll(
      Authentication authentication,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
    Pageable pageable = PageRequest.of(page, size);
    return ResponseEntity.ok(payablesService.findAll(authentication.getName(), pageable));
  }

  @Operation(summary = "Consultar una factura")
  @GetMapping("/{id}")
  public ResponseEntity<SupplierInvoiceResponse> findById(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(payablesService.findById(id, authentication.getName()));
  }

  @Operation(summary = "Registrar una factura")
  @PostMapping
  public ResponseEntity<SupplierInvoiceResponse> create(
      @Valid @RequestBody SupplierInvoiceRequest request,
      Authentication authentication) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(payablesService.create(authentication.getName(), request));
  }

  @Operation(summary = "Corregir una factura registrada o no conciliada")
  @PutMapping("/{id}")
  public ResponseEntity<SupplierInvoiceResponse> update(
      @PathVariable Long id,
      @Valid @RequestBody SupplierInvoiceRequest request,
      Authentication authentication) {
    return ResponseEntity.ok(payablesService.update(id, authentication.getName(), request));
  }

  @Operation(summary = "Conciliar una factura contra su orden aprobada")
  @PostMapping("/{id}/match")
  public ResponseEntity<SupplierInvoiceResponse> match(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(payablesService.match(id, authentication.getName()));
  }

  @Operation(summary = "Autorizar una factura conciliada para pago")
  @PostMapping("/{id}/approve-for-payment")
  public ResponseEntity<SupplierInvoiceResponse> approveForPayment(
      @PathVariable Long id,
      Authentication authentication) {
    return ResponseEntity.ok(
        payablesService.approveForPayment(id, authentication.getName()));
  }
}
