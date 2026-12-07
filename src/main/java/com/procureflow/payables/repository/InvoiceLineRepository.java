package com.procureflow.payables.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.payables.entity.InvoiceLine;

public interface InvoiceLineRepository extends JpaRepository<InvoiceLine, Long> {
}
