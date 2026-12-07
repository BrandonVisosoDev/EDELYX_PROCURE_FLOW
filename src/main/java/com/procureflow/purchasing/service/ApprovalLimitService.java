package com.procureflow.purchasing.service;

import java.util.List;

import com.procureflow.enums.Role;
import com.procureflow.purchasing.dto.ApprovalLimitRequest;
import com.procureflow.purchasing.dto.ApprovalLimitResponse;

public interface ApprovalLimitService {

  List<ApprovalLimitResponse> findAll();

  ApprovalLimitResponse save(Role role, ApprovalLimitRequest request);
}
