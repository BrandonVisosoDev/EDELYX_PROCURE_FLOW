package com.procureflow.purchasing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.procureflow.audit.api.AuditApi;
import com.procureflow.audit.api.AuditEventData;
import com.procureflow.enums.PurchaseOrderStatus;
import com.procureflow.enums.Role;
import com.procureflow.identity.api.AuthenticatedUser;
import com.procureflow.identity.api.IdentityApi;
import com.procureflow.purchasing.dto.RejectionRequest;
import com.procureflow.purchasing.dto.PurchaseOrderLineRequest;
import com.procureflow.purchasing.dto.PurchaseOrderRequest;
import com.procureflow.purchasing.dto.PurchaseOrderResponse;
import com.procureflow.purchasing.entity.ApprovalLimit;
import com.procureflow.purchasing.entity.PurchaseOrder;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderStateException;
import com.procureflow.purchasing.repository.ApprovalLimitRepository;
import com.procureflow.purchasing.repository.ApprovalStepRepository;
import com.procureflow.purchasing.repository.PurchaseOrderRepository;
import com.procureflow.suppliers.api.SupplierApi;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceImplTest {

  @Mock
  private PurchaseOrderRepository purchaseOrderRepository;
  @Mock
  private ApprovalStepRepository approvalStepRepository;
  @Mock
  private ApprovalLimitRepository approvalLimitRepository;
  @Mock
  private IdentityApi identityApi;
  @Mock
  private SupplierApi supplierApi;
  @Mock
  private AuditApi auditApi;

  private PurchaseOrderServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new PurchaseOrderServiceImpl(
        purchaseOrderRepository,
        approvalStepRepository,
        approvalLimitRepository,
        identityApi,
        supplierApi,
        auditApi);
  }

  @Test
  void createCalculatesLineAndOrderTotalsOnServer() {
    when(identityApi.getAuthenticatedUser("requester@example.com"))
        .thenReturn(new AuthenticatedUser(5L, 2L, Role.REQUESTER, true));
    when(supplierApi.isActiveSupplier(12L)).thenReturn(true);
    when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> {
      PurchaseOrder order = invocation.getArgument(0);
      order.setId(41L);
      return order;
    });

    PurchaseOrderRequest request = new PurchaseOrderRequest(
        12L,
        "  Equipo  ",
        List.of(new PurchaseOrderLineRequest("Monitor", 2, new BigDecimal("125.50"))));

    PurchaseOrderResponse response = service.create("requester@example.com", request);

    assertEquals(PurchaseOrderStatus.DRAFT, response.status());
    assertEquals("Equipo", response.description());
    assertEquals(0, new BigDecimal("251.00").compareTo(response.totalAmount()));
    assertEquals(0, new BigDecimal("251.00").compareTo(response.lines().getFirst().lineTotal()));
    assertEquals(5L, response.requesterId());
    verify(purchaseOrderRepository).save(any(PurchaseOrder.class));
    verify(auditApi).record(new AuditEventData(
        "PURCHASE_ORDER", 41L, "CREATED", 5L, "Purchase order created as draft."));
  }

  @Test
  void submitRejectsOrderWhenNoEligibleApproverExists() {
    PurchaseOrder order = new PurchaseOrder();
    order.setId(41L);
    order.setRequesterId(5L);
    order.setTotalAmount(new BigDecimal("251.00"));
    order.setStatus(PurchaseOrderStatus.DRAFT);
    when(identityApi.getAuthenticatedUser("requester@example.com"))
        .thenReturn(new AuthenticatedUser(5L, 2L, Role.REQUESTER, true));
    when(purchaseOrderRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(order));
    when(approvalLimitRepository.findByMaxAmountGreaterThanEqualOrderByMaxAmountAsc(
        order.getTotalAmount())).thenReturn(List.of());

    assertThrows(
        InvalidPurchaseOrderStateException.class,
        () -> service.submit(41L, "requester@example.com"));
  }

  @Test
  void submitMovesDraftToPendingWhenEligibleApproverExists() {
    PurchaseOrder order = new PurchaseOrder();
    order.setId(41L);
    order.setRequesterId(5L);
    order.setTotalAmount(new BigDecimal("251.00"));
    order.setStatus(PurchaseOrderStatus.DRAFT);
    ApprovalLimit limit = new ApprovalLimit();
    limit.setRole(Role.APPROVER);
    limit.setMaxAmount(new BigDecimal("300.00"));
    when(identityApi.getAuthenticatedUser("requester@example.com"))
        .thenReturn(new AuthenticatedUser(5L, 2L, Role.REQUESTER, true));
    when(purchaseOrderRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(order));
    when(approvalLimitRepository.findByMaxAmountGreaterThanEqualOrderByMaxAmountAsc(
        order.getTotalAmount())).thenReturn(List.of(limit));
    when(identityApi.hasActiveUserWithRoleOtherThan(Role.APPROVER, 5L)).thenReturn(true);
    when(purchaseOrderRepository.save(order)).thenReturn(order);

    PurchaseOrderResponse response = service.submit(41L, "requester@example.com");

    assertEquals(PurchaseOrderStatus.PENDING_APPROVAL, response.status());
  }

  @Test
  void approverCannotDecideOrderAboveTheirLimit() {
    PurchaseOrder order = new PurchaseOrder();
    order.setId(41L);
    order.setRequesterId(5L);
    order.setTotalAmount(new BigDecimal("251.00"));
    order.setStatus(PurchaseOrderStatus.PENDING_APPROVAL);
    ApprovalLimit limit = new ApprovalLimit();
    limit.setRole(Role.APPROVER);
    limit.setMaxAmount(new BigDecimal("200.00"));
    when(identityApi.getAuthenticatedUser("approver@example.com"))
        .thenReturn(new AuthenticatedUser(6L, 2L, Role.APPROVER, true));
    when(purchaseOrderRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(order));
    when(approvalLimitRepository.findByRole(Role.APPROVER)).thenReturn(Optional.of(limit));

    assertThrows(
        AccessDeniedException.class,
        () -> service.approve(41L, "approver@example.com", null));
  }

  @Test
  void rejectStoresReasonAndChangesOrderStatus() {
    PurchaseOrder order = new PurchaseOrder();
    order.setId(41L);
    order.setRequesterId(5L);
    order.setTotalAmount(new BigDecimal("100.00"));
    order.setStatus(PurchaseOrderStatus.PENDING_APPROVAL);
    ApprovalLimit limit = new ApprovalLimit();
    limit.setRole(Role.APPROVER);
    limit.setMaxAmount(new BigDecimal("200.00"));
    when(identityApi.getAuthenticatedUser("approver@example.com"))
        .thenReturn(new AuthenticatedUser(6L, 2L, Role.APPROVER, true));
    when(purchaseOrderRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(order));
    when(approvalLimitRepository.findByRole(Role.APPROVER)).thenReturn(Optional.of(limit));
    when(approvalStepRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(approvalStepRepository.findByPurchaseOrderIdOrderByDecidedAtDesc(41L))
        .thenAnswer(invocation -> order.getApprovalSteps());
    when(purchaseOrderRepository.save(order)).thenReturn(order);

    PurchaseOrderResponse response = service.reject(
        41L,
        "approver@example.com",
        new RejectionRequest("Fuera de presupuesto"));

    assertEquals(PurchaseOrderStatus.REJECTED, response.status());
    assertEquals("Fuera de presupuesto", response.approvalSteps().getFirst().comment());
  }
}
