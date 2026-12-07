package com.procureflow.purchasing.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.enums.Role;
import com.procureflow.purchasing.entity.ApprovalLimit;

public interface ApprovalLimitRepository extends JpaRepository<ApprovalLimit, Long> {

  Optional<ApprovalLimit> findByRole(Role role);

  List<ApprovalLimit> findByMaxAmountGreaterThanEqualOrderByMaxAmountAsc(BigDecimal amount);

  boolean existsByRole(Role role);
}
