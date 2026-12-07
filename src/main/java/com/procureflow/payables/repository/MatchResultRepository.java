package com.procureflow.payables.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.payables.entity.MatchResult;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

  List<MatchResult> findByInvoiceIdOrderByCheckedAtDescIdDesc(Long invoiceId);
}
