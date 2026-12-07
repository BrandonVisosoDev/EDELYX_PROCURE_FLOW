package com.procureflow.payables.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.procureflow.payables.dto.PaymentRequest;
import com.procureflow.payables.dto.PaymentResponse;
import com.procureflow.payables.service.PayablesService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Pagos", description = "Registro manual y cancelación de pagos")
@RestController
@PreAuthorize("hasAnyRole('TREASURY', 'ADMIN')")
public class PaymentController {

  private final PayablesService payablesService;

  public PaymentController(PayablesService payablesService) {
    this.payablesService = payablesService;
  }

  @Operation(summary = "Consultar pagos de una factura")
  @GetMapping("/api/invoices/{invoiceId}/payments")
  public ResponseEntity<List<PaymentResponse>> findPayments(
      @PathVariable Long invoiceId,
      Authentication authentication) {
    return ResponseEntity.ok(
        payablesService.findPayments(invoiceId, authentication.getName()));
  }

  @Operation(summary = "Registrar un pago manual")
  @PostMapping("/api/invoices/{invoiceId}/payments")
  public ResponseEntity<PaymentResponse> registerPayment(
      @PathVariable Long invoiceId,
      @Valid @RequestBody PaymentRequest request,
      Authentication authentication) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(payablesService.registerPayment(invoiceId, authentication.getName(), request));
  }

  @Operation(summary = "Cancelar un pago")
  @PostMapping("/api/payments/{paymentId}/cancel")
  public ResponseEntity<PaymentResponse> cancelPayment(
      @PathVariable Long paymentId,
      Authentication authentication) {
    return ResponseEntity.ok(
        payablesService.cancelPayment(paymentId, authentication.getName()));
  }
}
