package com.procureflow.payables.exception;

public class SupplierInvoiceNotFoundException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public SupplierInvoiceNotFoundException(Long id) {
    super("Supplier invoice with ID " + id + " was not found.");
  }
}
