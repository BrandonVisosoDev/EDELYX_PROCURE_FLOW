package com.procureflow.payables.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.procureflow.enums.PaymentStatus;
import com.procureflow.payables.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

  List<Payment> findByInvoiceIdOrderByPaymentDateDescIdDesc(Long invoiceId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select payment from Payment payment where payment.id = :id")
  Optional<Payment> findByIdForUpdate(@Param("id") Long id);

  @Query("""
      select coalesce(sum(payment.amount), 0)
      from Payment payment
      where payment.invoice.id = :invoiceId and payment.status = :status
      """)
  BigDecimal sumAmountByInvoiceIdAndStatus(
      @Param("invoiceId") Long invoiceId,
      @Param("status") PaymentStatus status);
}
