package com.procureflow.purchasing.repository;

import java.math.BigDecimal;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.enums.PurchaseOrderStatus;
import com.procureflow.purchasing.entity.PurchaseOrder;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select po from PurchaseOrder po where po.id = :id")
  Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);

  Page<PurchaseOrder> findByRequesterId(Long requesterId, Pageable pageable);

  Page<PurchaseOrder> findByStatus(PurchaseOrderStatus status, Pageable pageable);

  Page<PurchaseOrder> findByStatusAndTotalAmountLessThanEqual(
      PurchaseOrderStatus status,
      BigDecimal totalAmount,
      Pageable pageable);

  Page<PurchaseOrder> findByRequesterIdAndStatus(
      Long requesterId,
      PurchaseOrderStatus status,
      Pageable pageable);
}
