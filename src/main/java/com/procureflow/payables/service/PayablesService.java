package com.procureflow.payables.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.procureflow.payables.dto.PaymentRequest;
import com.procureflow.payables.dto.PaymentResponse;
import com.procureflow.payables.dto.SupplierInvoiceRequest;
import com.procureflow.payables.dto.SupplierInvoiceResponse;

public interface PayablesService {

  Page<SupplierInvoiceResponse> findAll(String userEmail, Pageable pageable);

  SupplierInvoiceResponse findById(Long id, String userEmail);

  SupplierInvoiceResponse create(String userEmail, SupplierInvoiceRequest request);

  SupplierInvoiceResponse update(Long id, String userEmail, SupplierInvoiceRequest request);

  SupplierInvoiceResponse match(Long id, String userEmail);

  SupplierInvoiceResponse approveForPayment(Long id, String userEmail);

  List<PaymentResponse> findPayments(Long invoiceId, String userEmail);

  PaymentResponse registerPayment(Long invoiceId, String userEmail, PaymentRequest request);

  PaymentResponse cancelPayment(Long paymentId, String userEmail);
}
