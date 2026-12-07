package com.procureflow.purchasing.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.purchasing.entity.ApprovalStep;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {

  List<ApprovalStep> findByPurchaseOrderIdOrderByDecidedAtDesc(Long purchaseOrderId);
}
