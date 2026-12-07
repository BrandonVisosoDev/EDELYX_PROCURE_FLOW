package com.procureflow.purchasing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.procureflow.enums.Role;
import com.procureflow.purchasing.dto.ApprovalLimitRequest;
import com.procureflow.purchasing.entity.ApprovalLimit;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderDataException;
import com.procureflow.purchasing.repository.ApprovalLimitRepository;

@ExtendWith(MockitoExtension.class)
class ApprovalLimitServiceImplTest {

  @Mock
  private ApprovalLimitRepository approvalLimitRepository;

  private ApprovalLimitServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new ApprovalLimitServiceImpl(approvalLimitRepository);
  }

  @Test
  void saveCreatesOrUpdatesAnApproverLimit() {
    when(approvalLimitRepository.findByRole(Role.APPROVER)).thenReturn(Optional.empty());
    when(approvalLimitRepository.save(any(ApprovalLimit.class))).thenAnswer(invocation -> {
      ApprovalLimit limit = invocation.getArgument(0);
      limit.setId(1L);
      return limit;
    });

    var response = service.save(
        Role.APPROVER,
        new ApprovalLimitRequest(new BigDecimal("2500.00")));

    assertEquals(Role.APPROVER, response.role());
    assertEquals(0, new BigDecimal("2500.00").compareTo(response.maxAmount()));
    verify(approvalLimitRepository).save(any(ApprovalLimit.class));
  }

  @Test
  void saveRejectsRolesThatCannotApprove() {
    assertThrows(
        InvalidPurchaseOrderDataException.class,
        () -> service.save(Role.REQUESTER, new ApprovalLimitRequest(BigDecimal.ONE)));
  }
}
