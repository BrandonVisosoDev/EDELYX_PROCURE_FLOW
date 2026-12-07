package com.procureflow.purchasing.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.audit.api.AuditApi;
import com.procureflow.audit.api.AuditEventData;
import com.procureflow.enums.ApprovalDecision;
import com.procureflow.enums.PurchaseOrderStatus;
import com.procureflow.enums.Role;
import com.procureflow.identity.api.AuthenticatedUser;
import com.procureflow.identity.api.IdentityApi;
import com.procureflow.purchasing.dto.ApprovalDecisionRequest;
import com.procureflow.purchasing.dto.ApprovalStepResponse;
import com.procureflow.purchasing.dto.PurchaseOrderLineRequest;
import com.procureflow.purchasing.dto.PurchaseOrderLineResponse;
import com.procureflow.purchasing.dto.PurchaseOrderRequest;
import com.procureflow.purchasing.dto.PurchaseOrderResponse;
import com.procureflow.purchasing.dto.RejectionRequest;
import com.procureflow.purchasing.entity.ApprovalLimit;
import com.procureflow.purchasing.entity.ApprovalStep;
import com.procureflow.purchasing.entity.PurchaseOrder;
import com.procureflow.purchasing.entity.PurchaseOrderLine;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderDataException;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderStateException;
import com.procureflow.purchasing.exception.PurchaseOrderNotFoundException;
import com.procureflow.purchasing.repository.ApprovalLimitRepository;
import com.procureflow.purchasing.repository.ApprovalStepRepository;
import com.procureflow.purchasing.repository.PurchaseOrderRepository;
import com.procureflow.suppliers.api.SupplierApi;

@Service
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  private final PurchaseOrderRepository purchaseOrderRepository;
  private final ApprovalStepRepository approvalStepRepository;
  private final ApprovalLimitRepository approvalLimitRepository;
  private final IdentityApi identityApi;
  private final SupplierApi supplierApi;
  private final AuditApi auditApi;

  public PurchaseOrderServiceImpl(
      PurchaseOrderRepository purchaseOrderRepository,
      ApprovalStepRepository approvalStepRepository,
      ApprovalLimitRepository approvalLimitRepository,
      IdentityApi identityApi,
      SupplierApi supplierApi,
      AuditApi auditApi) {
    this.purchaseOrderRepository = purchaseOrderRepository;
    this.approvalStepRepository = approvalStepRepository;
    this.approvalLimitRepository = approvalLimitRepository;
    this.identityApi = identityApi;
    this.supplierApi = supplierApi;
    this.auditApi = auditApi;
  }

  @Override
  @Transactional(readOnly = true)
  public Page<PurchaseOrderResponse> findAll(String userEmail, Pageable pageable) {
    AuthenticatedUser user = currentUser(userEmail);

    return switch (user.role()) {
      case REQUESTER -> purchaseOrderRepository.findByRequesterId(user.id(), pageable)
          .map(this::toResponse);
      case APPROVER -> findOrdersForApprover(user, pageable);
      case ADMIN -> purchaseOrderRepository.findAll(pageable).map(this::toResponse);
      case TREASURY -> throw new AccessDeniedException("Treasury cannot access purchase orders.");
    };
  }

  @Override
  @Transactional(readOnly = true)
  public PurchaseOrderResponse findById(Long id, String userEmail) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrder(id);
    ensureCanView(order, user);
    return toResponse(order);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse create(String userEmail, PurchaseOrderRequest request) {
    AuthenticatedUser user = currentUser(userEmail);
    requireRole(user, Role.REQUESTER);
    requireActiveDepartment(user);
    validateSupplier(request.supplierId());

    LocalDateTime now = now();
    PurchaseOrder order = new PurchaseOrder();
    order.setNumber(generateNumber());
    order.setSupplierId(request.supplierId());
    order.setRequesterId(user.id());
    order.setDepartmentId(user.departmentId());
    order.setDescription(request.description().trim());
    order.setStatus(PurchaseOrderStatus.DRAFT);
    order.setCreatedAt(now);
    order.setUpdatedAt(now);
    replaceLines(order, request.lines());

    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "CREATED", user.id(), "Purchase order created as draft.");
    return toResponse(savedOrder);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse update(Long id, String userEmail, PurchaseOrderRequest request) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrderForUpdate(id);
    ensureOwner(order, user);
    requireStatus(order, PurchaseOrderStatus.DRAFT);
    validateSupplier(request.supplierId());

    order.setSupplierId(request.supplierId());
    order.setDescription(request.description().trim());
    replaceLines(order, request.lines());
    order.setUpdatedAt(now());

    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "UPDATED", user.id(), "Draft purchase order updated.");
    return toResponse(savedOrder);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse submit(Long id, String userEmail) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrderForUpdate(id);
    ensureOwner(order, user);
    requireStatus(order, PurchaseOrderStatus.DRAFT);

    boolean eligibleApproverExists = approvalLimitRepository
        .findByMaxAmountGreaterThanEqualOrderByMaxAmountAsc(order.getTotalAmount())
        .stream()
        .map(ApprovalLimit::getRole)
        .filter(role -> role == Role.APPROVER || role == Role.ADMIN)
        .anyMatch(role -> identityApi.hasActiveUserWithRoleOtherThan(role, user.id()));

    if (!eligibleApproverExists) {
      throw new InvalidPurchaseOrderStateException(
          "No active approver has a configured limit that covers this order.");
    }

    order.setStatus(PurchaseOrderStatus.PENDING_APPROVAL);
    order.setUpdatedAt(now());
    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "SUBMITTED", user.id(), "Purchase order submitted for approval.");
    return toResponse(savedOrder);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse approve(
      Long id,
      String userEmail,
      ApprovalDecisionRequest request) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrderForUpdate(id);
    requireStatus(order, PurchaseOrderStatus.PENDING_APPROVAL);
    ensureCanApprove(order, user);

    recordDecision(order, user, ApprovalDecision.APPROVED,
        request == null ? null : normalizeOptional(request.comment()));
    order.setStatus(PurchaseOrderStatus.APPROVED);
    order.setUpdatedAt(now());
    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "APPROVED", user.id(), "Purchase order approved.");
    return toResponse(savedOrder);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse reject(Long id, String userEmail, RejectionRequest request) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrderForUpdate(id);
    requireStatus(order, PurchaseOrderStatus.PENDING_APPROVAL);
    ensureCanApprove(order, user);

    recordDecision(order, user, ApprovalDecision.REJECTED, request.reason().trim());
    order.setStatus(PurchaseOrderStatus.REJECTED);
    order.setUpdatedAt(now());
    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "REJECTED", user.id(), "Purchase order rejected.");
    return toResponse(savedOrder);
  }

  @Override
  @Transactional
  public PurchaseOrderResponse cancel(Long id, String userEmail) {
    AuthenticatedUser user = currentUser(userEmail);
    PurchaseOrder order = findOrderForUpdate(id);
    ensureOwner(order, user);

    if (order.getStatus() != PurchaseOrderStatus.DRAFT
        && order.getStatus() != PurchaseOrderStatus.PENDING_APPROVAL) {
      throw new InvalidPurchaseOrderStateException(
          "Only draft or pending purchase orders can be cancelled.");
    }

    order.setStatus(PurchaseOrderStatus.CANCELLED);
    order.setUpdatedAt(now());
    PurchaseOrder savedOrder = purchaseOrderRepository.save(order);
    recordAudit(savedOrder.getId(), "CANCELLED", user.id(), "Purchase order cancelled.");
    return toResponse(savedOrder);
  }

  private Page<PurchaseOrderResponse> findOrdersForApprover(
      AuthenticatedUser user,
      Pageable pageable) {
    ApprovalLimit limit = approvalLimitRepository.findByRole(user.role()).orElse(null);
    if (limit == null) {
      return Page.empty(pageable);
    }

    return purchaseOrderRepository.findByStatusAndTotalAmountLessThanEqual(
        PurchaseOrderStatus.PENDING_APPROVAL,
        limit.getMaxAmount(),
        pageable).map(this::toResponse);
  }

  private void ensureCanView(PurchaseOrder order, AuthenticatedUser user) {
    if (user.role() == Role.ADMIN) {
      return;
    }
    if (user.role() == Role.REQUESTER && order.getRequesterId().equals(user.id())) {
      return;
    }
    if (user.role() == Role.APPROVER
        && order.getStatus() == PurchaseOrderStatus.PENDING_APPROVAL) {
      ensureCanApprove(order, user);
      return;
    }
    throw new AccessDeniedException("You cannot access this purchase order.");
  }

  private void ensureCanApprove(PurchaseOrder order, AuthenticatedUser user) {
    if (user.role() != Role.APPROVER && user.role() != Role.ADMIN) {
      throw new AccessDeniedException("Only an approver can decide this purchase order.");
    }
    if (order.getRequesterId().equals(user.id())) {
      throw new AccessDeniedException("A requester cannot approve their own purchase order.");
    }

    ApprovalLimit limit = approvalLimitRepository.findByRole(user.role())
        .orElseThrow(() -> new AccessDeniedException("No approval limit is configured for this role."));
    if (order.getTotalAmount().compareTo(limit.getMaxAmount()) > 0) {
      throw new AccessDeniedException("The purchase order exceeds your approval limit.");
    }
  }

  private void ensureOwner(PurchaseOrder order, AuthenticatedUser user) {
    requireRole(user, Role.REQUESTER);
    if (!order.getRequesterId().equals(user.id())) {
      throw new AccessDeniedException("Only the requester can modify this purchase order.");
    }
  }

  private void requireRole(AuthenticatedUser user, Role role) {
    if (user.role() != role) {
      throw new AccessDeniedException("This operation is not allowed for your role.");
    }
  }

  private void requireActiveDepartment(AuthenticatedUser user) {
    if (user.departmentId() == null || !user.departmentActive()) {
      throw new InvalidPurchaseOrderDataException(
          "An active department is required to create a purchase order.");
    }
  }

  private void validateSupplier(Long supplierId) {
    if (!supplierApi.isActiveSupplier(supplierId)) {
      throw new InvalidPurchaseOrderDataException(
          "The supplier does not exist or is inactive.");
    }
  }

  private AuthenticatedUser currentUser(String email) {
    return identityApi.getAuthenticatedUser(email);
  }

  private PurchaseOrder findOrder(Long id) {
    return purchaseOrderRepository.findById(id)
        .orElseThrow(() -> new PurchaseOrderNotFoundException(id));
  }

  private PurchaseOrder findOrderForUpdate(Long id) {
    return purchaseOrderRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new PurchaseOrderNotFoundException(id));
  }

  private void requireStatus(PurchaseOrder order, PurchaseOrderStatus expected) {
    if (order.getStatus() != expected) {
      throw new InvalidPurchaseOrderStateException(
          "Purchase order must be " + expected + " to perform this operation.");
    }
  }

  private void replaceLines(PurchaseOrder order, List<PurchaseOrderLineRequest> requests) {
    order.getLines().clear();
    BigDecimal total = BigDecimal.ZERO;

    for (PurchaseOrderLineRequest request : requests) {
      BigDecimal lineTotal = request.unitPrice().multiply(BigDecimal.valueOf(request.quantity()));
      PurchaseOrderLine line = new PurchaseOrderLine();
      line.setPurchaseOrder(order);
      line.setDescription(request.description().trim());
      line.setQuantity(request.quantity());
      line.setUnitPrice(request.unitPrice());
      line.setLineTotal(lineTotal);
      order.getLines().add(line);
      total = total.add(lineTotal);
    }

    order.setTotalAmount(total);
  }

  private void recordDecision(
      PurchaseOrder order,
      AuthenticatedUser user,
      ApprovalDecision decision,
      String comment) {
    ApprovalStep step = new ApprovalStep();
    step.setPurchaseOrder(order);
    step.setApproverId(user.id());
    step.setDecision(decision);
    step.setComment(comment);
    step.setDecidedAt(now());
    approvalStepRepository.save(step);
    order.getApprovalSteps().add(step);
  }

  private PurchaseOrderResponse toResponse(PurchaseOrder order) {
    List<PurchaseOrderLineResponse> lines = order.getLines().stream()
        .map(line -> new PurchaseOrderLineResponse(
            line.getId(),
            line.getDescription(),
            line.getQuantity(),
            line.getUnitPrice(),
            line.getLineTotal()))
        .toList();

    List<ApprovalStepResponse> approvalSteps = approvalStepRepository
        .findByPurchaseOrderIdOrderByDecidedAtDesc(order.getId())
        .stream()
        .map(step -> new ApprovalStepResponse(
            step.getId(),
            step.getApproverId(),
            step.getDecision(),
            step.getComment(),
            step.getDecidedAt()))
        .toList();

    return new PurchaseOrderResponse(
        order.getId(),
        order.getNumber(),
        order.getSupplierId(),
        order.getRequesterId(),
        order.getDepartmentId(),
        order.getDescription(),
        order.getTotalAmount(),
        order.getStatus(),
        order.getCreatedAt(),
        order.getUpdatedAt(),
        lines,
        approvalSteps);
  }

  private String generateNumber() {
    return "PO-" + LocalDateTime.now(BUSINESS_ZONE).getYear() + "-"
        + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
  }

  private LocalDateTime now() {
    return LocalDateTime.now(BUSINESS_ZONE);
  }

  private void recordAudit(Long entityId, String action, Long userId, String details) {
    auditApi.record(new AuditEventData("PURCHASE_ORDER", entityId, action, userId, details));
  }

  private String normalizeOptional(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
