package com.procureflow.payables.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.audit.api.AuditApi;
import com.procureflow.audit.api.AuditEventData;
import com.procureflow.enums.InvoiceStatus;
import com.procureflow.enums.MatchStatus;
import com.procureflow.enums.PaymentStatus;
import com.procureflow.enums.PurchaseOrderStatus;
import com.procureflow.enums.Role;
import com.procureflow.identity.api.AuthenticatedUser;
import com.procureflow.identity.api.IdentityApi;
import com.procureflow.payables.dto.InvoiceLineRequest;
import com.procureflow.payables.dto.InvoiceLineResponse;
import com.procureflow.payables.dto.MatchResultResponse;
import com.procureflow.payables.dto.PaymentRequest;
import com.procureflow.payables.dto.PaymentResponse;
import com.procureflow.payables.dto.SupplierInvoiceRequest;
import com.procureflow.payables.dto.SupplierInvoiceResponse;
import com.procureflow.payables.entity.InvoiceLine;
import com.procureflow.payables.entity.MatchResult;
import com.procureflow.payables.entity.Payment;
import com.procureflow.payables.entity.SupplierInvoice;
import com.procureflow.payables.exception.DuplicateSupplierInvoiceException;
import com.procureflow.payables.exception.InvalidInvoiceDataException;
import com.procureflow.payables.exception.InvalidInvoiceStateException;
import com.procureflow.payables.exception.PaymentNotFoundException;
import com.procureflow.payables.exception.SupplierInvoiceNotFoundException;
import com.procureflow.payables.repository.MatchResultRepository;
import com.procureflow.payables.repository.PaymentRepository;
import com.procureflow.payables.repository.SupplierInvoiceRepository;
import com.procureflow.purchasing.api.PurchaseOrderApi;
import com.procureflow.purchasing.api.PurchaseOrderSummary;
import com.procureflow.suppliers.api.SupplierApi;

@Service
public class PayablesServiceImpl implements PayablesService {

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  private final SupplierInvoiceRepository invoiceRepository;
  private final MatchResultRepository matchResultRepository;
  private final PaymentRepository paymentRepository;
  private final IdentityApi identityApi;
  private final SupplierApi supplierApi;
  private final PurchaseOrderApi purchaseOrderApi;
  private final AuditApi auditApi;

  public PayablesServiceImpl(
      SupplierInvoiceRepository invoiceRepository,
      MatchResultRepository matchResultRepository,
      PaymentRepository paymentRepository,
      IdentityApi identityApi,
      SupplierApi supplierApi,
      PurchaseOrderApi purchaseOrderApi,
      AuditApi auditApi) {
    this.invoiceRepository = invoiceRepository;
    this.matchResultRepository = matchResultRepository;
    this.paymentRepository = paymentRepository;
    this.identityApi = identityApi;
    this.supplierApi = supplierApi;
    this.purchaseOrderApi = purchaseOrderApi;
    this.auditApi = auditApi;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<SupplierInvoiceResponse> findAll(String userEmail, Pageable pageable) {
    requireTreasuryOrAdmin(userEmail);
    return invoiceRepository.findAll(pageable).map(this::toResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public SupplierInvoiceResponse findById(Long id, String userEmail) {
    requireTreasuryOrAdmin(userEmail);
    return toResponse(findInvoice(id));
  }

  @Override
  @Transactional
  public SupplierInvoiceResponse create(String userEmail, SupplierInvoiceRequest request) {
    AuthenticatedUser user = requireTreasuryOrAdmin(userEmail);
    validateDates(request.issueDate(), request.dueDate());
    validateSupplierAndOrder(request.supplierId(), request.purchaseOrderId());

    String invoiceNumber = request.invoiceNumber().trim();
    if (invoiceRepository.existsBySupplierIdAndInvoiceNumber(request.supplierId(), invoiceNumber)) {
      throw new DuplicateSupplierInvoiceException(
          "An invoice with this number already exists for the supplier.");
    }
    if (invoiceRepository.existsByPurchaseOrderId(request.purchaseOrderId())) {
      throw new DuplicateSupplierInvoiceException(
          "The purchase order already has a registered invoice.");
    }

    LocalDateTime now = now();
    SupplierInvoice invoice = new SupplierInvoice();
    invoice.setInvoiceNumber(invoiceNumber);
    invoice.setSupplierId(request.supplierId());
    invoice.setPurchaseOrderId(request.purchaseOrderId());
    invoice.setIssueDate(request.issueDate());
    invoice.setDueDate(request.dueDate());
    invoice.setStatus(InvoiceStatus.REGISTERED);
    invoice.setCreatedAt(now);
    invoice.setUpdatedAt(now);
    replaceLines(invoice, request.lines());

    SupplierInvoice savedInvoice = invoiceRepository.save(invoice);
    recordAudit(
        "SUPPLIER_INVOICE", savedInvoice.getId(), "REGISTERED", user.id(),
        "Supplier invoice registered.");
    return toResponse(savedInvoice);
  }

  @Override
  @Transactional
  public SupplierInvoiceResponse update(
      Long id,
      String userEmail,
      SupplierInvoiceRequest request) {
    AuthenticatedUser user = requireTreasuryOrAdmin(userEmail);
    SupplierInvoice invoice = findInvoiceForUpdate(id);
    if (invoice.getStatus() != InvoiceStatus.REGISTERED
        && invoice.getStatus() != InvoiceStatus.MISMATCHED) {
      throw new InvalidInvoiceStateException(
          "Only registered or mismatched invoices can be edited.");
    }

    validateDates(request.issueDate(), request.dueDate());
    validateSupplierAndOrder(request.supplierId(), request.purchaseOrderId());
    String invoiceNumber = request.invoiceNumber().trim();
    if (invoiceRepository.existsBySupplierIdAndInvoiceNumberAndIdNot(
        request.supplierId(), invoiceNumber, id)) {
      throw new DuplicateSupplierInvoiceException(
          "An invoice with this number already exists for the supplier.");
    }
    if (!invoice.getPurchaseOrderId().equals(request.purchaseOrderId())
        && invoiceRepository.existsByPurchaseOrderId(request.purchaseOrderId())) {
      throw new DuplicateSupplierInvoiceException(
          "The purchase order already has a registered invoice.");
    }

    invoice.setInvoiceNumber(invoiceNumber);
    invoice.setSupplierId(request.supplierId());
    invoice.setPurchaseOrderId(request.purchaseOrderId());
    invoice.setIssueDate(request.issueDate());
    invoice.setDueDate(request.dueDate());
    invoice.setStatus(InvoiceStatus.REGISTERED);
    invoice.setUpdatedAt(now());
    replaceLines(invoice, request.lines());
    SupplierInvoice savedInvoice = invoiceRepository.save(invoice);
    recordAudit("SUPPLIER_INVOICE", savedInvoice.getId(), "UPDATED", user.id(),
        "Registered invoice corrected.");
    return toResponse(savedInvoice);
  }

  @Override
  @Transactional
  public SupplierInvoiceResponse match(Long id, String userEmail) {
    AuthenticatedUser user = requireTreasuryOrAdmin(userEmail);
    SupplierInvoice invoice = findInvoiceForUpdate(id);
    if (invoice.getStatus() != InvoiceStatus.REGISTERED
        && invoice.getStatus() != InvoiceStatus.MISMATCHED) {
      throw new InvalidInvoiceStateException(
          "Only registered or mismatched invoices can be reconciled.");
    }

    PurchaseOrderSummary order = getPurchaseOrder(invoice.getPurchaseOrderId());
    BigDecimal difference = invoice.getTotalAmount().subtract(order.totalAmount());
    MatchStatus matchStatus = difference.signum() == 0
        ? MatchStatus.MATCHED
        : MatchStatus.MISMATCHED;
    String details = difference.signum() == 0
        ? "Invoice total matches the approved purchase order."
        : "Invoice total differs from the approved purchase order by " + difference + ".";

    MatchResult result = new MatchResult();
    result.setInvoice(invoice);
    result.setStatus(matchStatus);
    result.setDifferenceAmount(difference);
    result.setDetails(details);
    result.setCheckedAt(now());
    matchResultRepository.save(result);
    invoice.getMatchResults().add(result);
    invoice.setStatus(matchStatus == MatchStatus.MATCHED
        ? InvoiceStatus.MATCHED
        : InvoiceStatus.MISMATCHED);
    invoice.setUpdatedAt(now());
    SupplierInvoice savedInvoice = invoiceRepository.save(invoice);
    recordAudit("SUPPLIER_INVOICE", savedInvoice.getId(), matchStatus.name(), user.id(), details);
    return toResponse(savedInvoice);
  }

  @Override
  @Transactional
  public SupplierInvoiceResponse approveForPayment(Long id, String userEmail) {
    AuthenticatedUser user = requireTreasuryOrAdmin(userEmail);
    SupplierInvoice invoice = findInvoiceForUpdate(id);
    if (invoice.getStatus() != InvoiceStatus.MATCHED) {
      throw new InvalidInvoiceStateException(
          "Only a reconciled invoice can be approved for payment.");
    }

    invoice.setStatus(InvoiceStatus.APPROVED_FOR_PAYMENT);
    invoice.setUpdatedAt(now());
    SupplierInvoice savedInvoice = invoiceRepository.save(invoice);
    recordAudit("SUPPLIER_INVOICE", savedInvoice.getId(), "APPROVED_FOR_PAYMENT", user.id(),
        "Matched invoice approved for payment.");
    return toResponse(savedInvoice);
  }

  @Override
  @Transactional(readOnly = true)
  public List<PaymentResponse> findPayments(Long invoiceId, String userEmail) {
    requireTreasuryOrAdmin(userEmail);
    findInvoice(invoiceId);
    return paymentRepository.findByInvoiceIdOrderByPaymentDateDescIdDesc(invoiceId)
        .stream()
        .map(this::toPaymentResponse)
        .toList();
  }

  @Override
  @Transactional
  public PaymentResponse registerPayment(
      Long invoiceId,
      String userEmail,
      PaymentRequest request) {
    AuthenticatedUser user = requireTreasuryOrAdmin(userEmail);
    SupplierInvoice invoice = findInvoiceForUpdate(invoiceId);
    if (invoice.getStatus() != InvoiceStatus.APPROVED_FOR_PAYMENT) {
      throw new InvalidInvoiceStateException(
          "Only invoices approved for payment can receive payments.");
    }

    BigDecimal paidAmount = paymentRepository.sumAmountByInvoiceIdAndStatus(
        invoiceId, PaymentStatus.REGISTERED);
    BigDecimal newPaidAmount = paidAmount.add(request.amount());
    if (newPaidAmount.compareTo(invoice.getTotalAmount()) > 0) {
      throw new InvalidInvoiceDataException(
          "Payment amount exceeds the invoice's outstanding balance.");
    }

    Payment payment = new Payment();
    payment.setInvoice(invoice);
    payment.setAmount(request.amount());
    payment.setPaymentDate(request.paymentDate());
    payment.setMethod(request.method());
    payment.setReference(request.reference().trim());
    payment.setStatus(PaymentStatus.REGISTERED);
    payment.setRegisteredById(user.id());
    Payment savedPayment = paymentRepository.save(payment);
    recordAudit("PAYMENT", savedPayment.getId(), "REGISTERED", user.id(),
        "Payment registered for invoice " + invoiceId + ".");

    if (newPaidAmount.compareTo(invoice.getTotalAmount()) == 0) {
      invoice.setStatus(InvoiceStatus.PAID);
      invoice.setUpdatedAt(now());
      invoiceRepository.save(invoice);
    }
    return toPaymentResponse(savedPayment);
  }

  @Override
  @Transactional
  public PaymentResponse cancelPayment(Long paymentId, String userEmail) {
    requireTreasuryOrAdmin(userEmail);
    Payment existingPayment = paymentRepository.findById(paymentId)
        .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    SupplierInvoice invoice = findInvoiceForUpdate(existingPayment.getInvoice().getId());
    Payment payment = paymentRepository.findByIdForUpdate(paymentId)
        .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    if (!payment.getInvoice().getId().equals(invoice.getId())) {
      throw new InvalidInvoiceStateException("Payment does not belong to the invoice.");
    }
    if (payment.getStatus() != PaymentStatus.REGISTERED) {
      throw new InvalidInvoiceStateException("Only registered payments can be cancelled.");
    }
    if (invoice.getStatus() != InvoiceStatus.APPROVED_FOR_PAYMENT
        && invoice.getStatus() != InvoiceStatus.PAID) {
      throw new InvalidInvoiceStateException(
          "Payments can only be cancelled while the invoice is awaiting payment or paid.");
    }

    payment.setStatus(PaymentStatus.CANCELLED);
    invoice.setStatus(InvoiceStatus.APPROVED_FOR_PAYMENT);
    invoice.setUpdatedAt(now());
    invoiceRepository.save(invoice);
    Payment savedPayment = paymentRepository.save(payment);
    AuthenticatedUser actor = identityApi.getAuthenticatedUser(userEmail);
    recordAudit("PAYMENT", savedPayment.getId(), "CANCELLED", actor.id(),
        "Payment cancelled for invoice " + invoice.getId() + ".");
    return toPaymentResponse(savedPayment);
  }

  private AuthenticatedUser requireTreasuryOrAdmin(String email) {
    AuthenticatedUser user = identityApi.getAuthenticatedUser(email);
    if (user.role() != Role.TREASURY && user.role() != Role.ADMIN) {
      throw new AccessDeniedException("Only Treasury or ADMIN can operate invoices and payments.");
    }
    return user;
  }

  private void validateDates(java.time.LocalDate issueDate, java.time.LocalDate dueDate) {
    if (dueDate.isBefore(issueDate)) {
      throw new InvalidInvoiceDataException("Due date cannot be before issue date.");
    }
  }

  private void validateSupplierAndOrder(Long supplierId, Long purchaseOrderId) {
    if (!supplierApi.isActiveSupplier(supplierId)) {
      throw new InvalidInvoiceDataException("The supplier does not exist or is inactive.");
    }
    PurchaseOrderSummary order = getPurchaseOrder(purchaseOrderId);
    if (order.status() != PurchaseOrderStatus.APPROVED) {
      throw new InvalidInvoiceStateException("Invoice requires an approved purchase order.");
    }
    if (!order.supplierId().equals(supplierId)) {
      throw new InvalidInvoiceDataException(
          "Invoice supplier must match the purchase order supplier.");
    }
  }

  private PurchaseOrderSummary getPurchaseOrder(Long purchaseOrderId) {
    PurchaseOrderSummary order = purchaseOrderApi.getPurchaseOrder(purchaseOrderId);
    if (order.status() != PurchaseOrderStatus.APPROVED) {
      throw new InvalidInvoiceStateException("Invoice requires an approved purchase order.");
    }
    return order;
  }

  private void replaceLines(SupplierInvoice invoice, List<InvoiceLineRequest> requests) {
    invoice.getLines().clear();
    BigDecimal total = BigDecimal.ZERO;
    for (InvoiceLineRequest request : requests) {
      BigDecimal lineTotal = request.unitPrice().multiply(BigDecimal.valueOf(request.quantity()));
      if (hasTooManyIntegerDigits(lineTotal)) {
        throw new InvalidInvoiceDataException("Invoice line amount exceeds the supported range.");
      }
      InvoiceLine line = new InvoiceLine();
      line.setInvoice(invoice);
      line.setDescription(request.description().trim());
      line.setQuantity(request.quantity());
      line.setUnitPrice(request.unitPrice());
      line.setLineTotal(lineTotal);
      invoice.getLines().add(line);
      total = total.add(lineTotal);
    }
    if (total.signum() <= 0) {
      throw new InvalidInvoiceDataException("Invoice total must be greater than zero.");
    }
    if (hasTooManyIntegerDigits(total)) {
      throw new InvalidInvoiceDataException("Invoice total exceeds the supported range.");
    }
    invoice.setTotalAmount(total);
  }

  private boolean hasTooManyIntegerDigits(BigDecimal amount) {
    return amount.precision() - amount.scale() > 17;
  }

  private SupplierInvoice findInvoice(Long id) {
    return invoiceRepository.findById(id)
        .orElseThrow(() -> new SupplierInvoiceNotFoundException(id));
  }

  private SupplierInvoice findInvoiceForUpdate(Long id) {
    return invoiceRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new SupplierInvoiceNotFoundException(id));
  }

  private SupplierInvoiceResponse toResponse(SupplierInvoice invoice) {
    BigDecimal paidAmount = paymentRepository.sumAmountByInvoiceIdAndStatus(
        invoice.getId(), PaymentStatus.REGISTERED);
    List<InvoiceLineResponse> lines = invoice.getLines().stream()
        .map(line -> new InvoiceLineResponse(
            line.getId(),
            line.getDescription(),
            line.getQuantity(),
            line.getUnitPrice(),
            line.getLineTotal()))
        .toList();
    List<MatchResultResponse> matchResults = matchResultRepository
        .findByInvoiceIdOrderByCheckedAtDescIdDesc(invoice.getId())
        .stream()
        .map(this::toMatchResponse)
        .toList();
    List<PaymentResponse> payments = paymentRepository
        .findByInvoiceIdOrderByPaymentDateDescIdDesc(invoice.getId())
        .stream()
        .map(this::toPaymentResponse)
        .toList();

    return new SupplierInvoiceResponse(
        invoice.getId(),
        invoice.getInvoiceNumber(),
        invoice.getSupplierId(),
        invoice.getPurchaseOrderId(),
        invoice.getIssueDate(),
        invoice.getDueDate(),
        invoice.getTotalAmount(),
        paidAmount,
        invoice.getTotalAmount().subtract(paidAmount),
        invoice.getStatus(),
        invoice.getCreatedAt(),
        invoice.getUpdatedAt(),
        lines,
        matchResults,
        payments);
  }

  private MatchResultResponse toMatchResponse(MatchResult result) {
    return new MatchResultResponse(
        result.getId(),
        result.getStatus(),
        result.getDifferenceAmount(),
        result.getDetails(),
        result.getCheckedAt());
  }

  private PaymentResponse toPaymentResponse(Payment payment) {
    return new PaymentResponse(
        payment.getId(),
        payment.getInvoice().getId(),
        payment.getAmount(),
        payment.getPaymentDate(),
        payment.getMethod(),
        payment.getReference(),
        payment.getStatus(),
        payment.getRegisteredById());
  }

  private LocalDateTime now() {
    return LocalDateTime.now(BUSINESS_ZONE);
  }

  private void recordAudit(
      String entityType,
      Long entityId,
      String action,
      Long userId,
      String details) {
    auditApi.record(new AuditEventData(entityType, entityId, action, userId, details));
  }
}
