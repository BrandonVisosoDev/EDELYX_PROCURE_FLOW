package com.procureflow.purchasing.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.enums.Role;
import com.procureflow.purchasing.dto.ApprovalLimitRequest;
import com.procureflow.purchasing.dto.ApprovalLimitResponse;
import com.procureflow.purchasing.entity.ApprovalLimit;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderDataException;
import com.procureflow.purchasing.repository.ApprovalLimitRepository;

@Service
public class ApprovalLimitServiceImpl implements ApprovalLimitService {

  private final ApprovalLimitRepository approvalLimitRepository;

  public ApprovalLimitServiceImpl(ApprovalLimitRepository approvalLimitRepository) {
    this.approvalLimitRepository = approvalLimitRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ApprovalLimitResponse> findAll() {
    return approvalLimitRepository.findAll().stream()
        .map(this::toResponse)
        .toList();
  }

  @Override
  @Transactional
  public ApprovalLimitResponse save(Role role, ApprovalLimitRequest request) {
    if (role != Role.APPROVER && role != Role.ADMIN) {
      throw new InvalidPurchaseOrderDataException(
          "Approval limits can only be configured for APPROVER or ADMIN.");
    }

    ApprovalLimit limit = approvalLimitRepository.findByRole(role)
        .orElseGet(ApprovalLimit::new);
    limit.setRole(role);
    limit.setMaxAmount(request.maxAmount());
    return toResponse(approvalLimitRepository.save(limit));
  }

  private ApprovalLimitResponse toResponse(ApprovalLimit limit) {
    return new ApprovalLimitResponse(limit.getId(), limit.getRole(), limit.getMaxAmount());
  }
}
