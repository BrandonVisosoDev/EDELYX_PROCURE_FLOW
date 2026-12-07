package com.procureflow.purchasing.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.procureflow.purchasing.dto.ApprovalDecisionRequest;
import com.procureflow.purchasing.dto.PurchaseOrderRequest;
import com.procureflow.purchasing.dto.PurchaseOrderResponse;
import com.procureflow.purchasing.dto.RejectionRequest;

public interface PurchaseOrderService {

  Page<PurchaseOrderResponse> findAll(String userEmail, Pageable pageable);

  PurchaseOrderResponse findById(Long id, String userEmail);

  PurchaseOrderResponse create(String userEmail, PurchaseOrderRequest request);

  PurchaseOrderResponse update(Long id, String userEmail, PurchaseOrderRequest request);

  PurchaseOrderResponse submit(Long id, String userEmail);

  PurchaseOrderResponse approve(Long id, String userEmail, ApprovalDecisionRequest request);

  PurchaseOrderResponse reject(Long id, String userEmail, RejectionRequest request);

  PurchaseOrderResponse cancel(Long id, String userEmail);
}
