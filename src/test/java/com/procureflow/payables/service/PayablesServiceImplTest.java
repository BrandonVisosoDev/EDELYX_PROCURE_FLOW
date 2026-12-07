package com.procureflow.payables.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.procureflow.audit.api.AuditApi;
import com.procureflow.audit.api.AuditEventData;
import com.procureflow.enums.InvoiceStatus;
import com.procureflow.enums.MatchStatus;
import com.procureflow.enums.PaymentMethod;
import com.procureflow.enums.PaymentStatus;
import com.procureflow.enums.PurchaseOrderStatus;
import com.procureflow.enums.Role;
import com.procureflow.identity.api.AuthenticatedUser;
import com.procureflow.identity.api.IdentityApi;
import com.procureflow.payables.dto.InvoiceLineRequest;
import com.procureflow.payables.dto.PaymentRequest;
import com.procureflow.payables.dto.SupplierInvoiceRequest;
import com.procureflow.payables.entity.MatchResult;
import com.procureflow.payables.entity.Payment;
import com.procureflow.payables.entity.SupplierInvoice;
import com.procureflow.payables.exception.InvalidInvoiceDataException;
import com.procureflow.payables.exception.InvalidInvoiceStateException;
import com.procureflow.payables.repository.MatchResultRepository;
import com.procureflow.payables.repository.PaymentRepository;
import com.procureflow.payables.repository.SupplierInvoiceRepository;
import com.procureflow.purchasing.api.PurchaseOrderApi;
import com.procureflow.purchasing.api.PurchaseOrderSummary;
import com.procureflow.suppliers.api.SupplierApi;

@ExtendWith(MockitoExtension.class)
class PayablesServiceImplTest {

  @Mock
  private SupplierInvoiceRepository invoiceRepository;

  @Mock
  private MatchResultRepository matchResultRepository;

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private IdentityApi identityApi;

  @Mock
  private SupplierApi supplierApi;

  @Mock
  private PurchaseOrderApi purchaseOrderApi;
  @Mock
  private AuditApi auditApi;

  @InjectMocks
  private PayablesServiceImpl payablesService;

  @BeforeEach
  void setUp() {
    when(identityApi.getAuthenticatedUser("treasury@example.com"))
        .thenReturn(new AuthenticatedUser(8L, 2L, Role.TREASURY, true));
  }

  @Test
  void createCalculatesInvoiceTotalOnServer() {
    when(supplierApi.isActiveSupplier(4L)).thenReturn(true);
    when(purchaseOrderApi.getPurchaseOrder(12L)).thenReturn(approvedOrder(4L, "50.00"));
    when(invoiceRepository.existsBySupplierIdAndInvoiceNumber(4L, "INV-4")).thenReturn(false);
    when(invoiceRepository.existsByPurchaseOrderId(12L)).thenReturn(false);
    when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(invocation -> {
      SupplierInvoice invoice = invocation.getArgument(0);
      invoice.setId(3L);
      return invoice;
    });
    prepareResponseQueries();

    var response = payablesService.create(
        "treasury@example.com",
        invoiceRequest("INV-4", 4L, 12L, "2", "12.50"));

    assertEquals(new BigDecimal("25.00"), response.totalAmount());
    assertEquals(new BigDecimal("25.00"), response.lines().getFirst().lineTotal());
    assertEquals(InvoiceStatus.REGISTERED, response.status());
    verify(auditApi).record(new AuditEventData(
        "SUPPLIER_INVOICE", 3L, "REGISTERED", 8L, "Supplier invoice registered."));
  }

  @Test
  void matchPersistsMismatchDifferenceAndStatus() {
    SupplierInvoice invoice = registeredInvoice(6L, "30.00");
    when(invoiceRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(invoice));
    when(purchaseOrderApi.getPurchaseOrder(9L)).thenReturn(approvedOrder(4L, "25.00"));
    when(matchResultRepository.save(any(MatchResult.class))).thenAnswer(invocation -> {
      MatchResult result = invocation.getArgument(0);
      result.setId(1L);
      return result;
    });
    when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(invocation -> invocation.getArgument(0));
    prepareResponseQueries();

    var response = payablesService.match(6L, "treasury@example.com");

    assertEquals(InvoiceStatus.MISMATCHED, response.status());
    assertEquals(MatchStatus.MISMATCHED, response.matchResults().getFirst().status());
    assertEquals(new BigDecimal("5.00"), response.matchResults().getFirst().differenceAmount());
  }

  @Test
  void rejectsInvoiceWhenOrderIsNotApproved() {
    when(supplierApi.isActiveSupplier(4L)).thenReturn(true);
    when(purchaseOrderApi.getPurchaseOrder(12L)).thenReturn(
        new PurchaseOrderSummary(12L, 4L, new BigDecimal("50.00"), PurchaseOrderStatus.DRAFT));

    assertThrows(
        InvalidInvoiceStateException.class,
        () -> payablesService.create(
            "treasury@example.com",
            invoiceRequest("INV-4", 4L, 12L, "1", "10.00")));
    verify(invoiceRepository, never()).save(any(SupplierInvoice.class));
  }

  @Test
  void doesNotAllowPaymentAboveOutstandingBalance() {
    SupplierInvoice invoice = new SupplierInvoice();
    invoice.setId(5L);
    invoice.setTotalAmount(new BigDecimal("100.00"));
    invoice.setStatus(InvoiceStatus.APPROVED_FOR_PAYMENT);
    when(invoiceRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(invoice));
    when(paymentRepository.sumAmountByInvoiceIdAndStatus(5L, PaymentStatus.REGISTERED))
        .thenReturn(new BigDecimal("85.00"));

    assertThrows(
        InvalidInvoiceDataException.class,
        () -> payablesService.registerPayment(
            5L,
            "treasury@example.com",
            paymentRequest("20.00")));
    verify(paymentRepository, never()).save(any(Payment.class));
  }

  @Test
  void finalPaymentMovesInvoiceToPaid() {
    SupplierInvoice invoice = new SupplierInvoice();
    invoice.setId(5L);
    invoice.setTotalAmount(new BigDecimal("100.00"));
    invoice.setStatus(InvoiceStatus.APPROVED_FOR_PAYMENT);
    when(invoiceRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(invoice));
    when(paymentRepository.sumAmountByInvoiceIdAndStatus(5L, PaymentStatus.REGISTERED))
        .thenReturn(new BigDecimal("20.00"));
    when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
      Payment payment = invocation.getArgument(0);
      payment.setId(22L);
      return payment;
    });
    when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var response = payablesService.registerPayment(
        5L,
        "treasury@example.com",
        paymentRequest("80.00"));

    assertEquals(PaymentStatus.REGISTERED, response.status());
    assertEquals(InvoiceStatus.PAID, invoice.getStatus());
    verify(invoiceRepository).save(invoice);
  }

  @Test
  void cancellationOfRegisteredPaymentRestoresPaymentableState() {
    SupplierInvoice invoice = new SupplierInvoice();
    invoice.setId(5L);
    invoice.setTotalAmount(new BigDecimal("100.00"));
    invoice.setStatus(InvoiceStatus.PAID);
    Payment payment = new Payment();
    payment.setId(22L);
    payment.setInvoice(invoice);
    payment.setAmount(new BigDecimal("100.00"));
    payment.setStatus(PaymentStatus.REGISTERED);
    when(paymentRepository.findById(22L)).thenReturn(Optional.of(payment));
    when(invoiceRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(invoice));
    when(paymentRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(payment));
    when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var response = payablesService.cancelPayment(22L, "treasury@example.com");

    assertEquals(PaymentStatus.CANCELLED, response.status());
    assertEquals(InvoiceStatus.APPROVED_FOR_PAYMENT, invoice.getStatus());
  }

  private void prepareResponseQueries() {
    when(paymentRepository.sumAmountByInvoiceIdAndStatus(any(), any()))
        .thenReturn(BigDecimal.ZERO);
    when(paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(any()))
        .thenReturn(List.of());
    when(matchResultRepository.findByInvoiceIdOrderByCheckedAtDescIdDesc(any()))
        .thenAnswer(invocation -> {
          Long invoiceId = invocation.getArgument(0);
          return invoiceId == 6L
              ? List.of(savedMismatch())
              : List.of();
        });
  }

  private MatchResult savedMismatch() {
    MatchResult result = new MatchResult();
    result.setId(1L);
    result.setStatus(MatchStatus.MISMATCHED);
    result.setDifferenceAmount(new BigDecimal("5.00"));
    result.setDetails("Mismatch");
    result.setCheckedAt(java.time.LocalDateTime.now());
    return result;
  }

  private SupplierInvoice registeredInvoice(Long id, String total) {
    SupplierInvoice invoice = new SupplierInvoice();
    invoice.setId(id);
    invoice.setPurchaseOrderId(9L);
    invoice.setSupplierId(4L);
    invoice.setTotalAmount(new BigDecimal(total));
    invoice.setStatus(InvoiceStatus.REGISTERED);
    return invoice;
  }

  private PurchaseOrderSummary approvedOrder(Long supplierId, String total) {
    return new PurchaseOrderSummary(
        12L, supplierId, new BigDecimal(total), PurchaseOrderStatus.APPROVED);
  }

  private SupplierInvoiceRequest invoiceRequest(
      String number,
      Long supplierId,
      Long orderId,
      String quantity,
      String unitPrice) {
    return new SupplierInvoiceRequest(
        number,
        supplierId,
        orderId,
        LocalDate.of(2026, 12, 1),
        LocalDate.of(2026, 12, 30),
        List.of(new InvoiceLineRequest(
            "Servicio",
            Integer.valueOf(quantity),
            new BigDecimal(unitPrice))));
  }

  private PaymentRequest paymentRequest(String amount) {
    return new PaymentRequest(
        new BigDecimal(amount),
        LocalDate.of(2026, 12, 7),
        PaymentMethod.TRANSFER,
        "REF-2026-1");
  }
}
