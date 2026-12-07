package com.procureflow.payables.exception;

public class DuplicateSupplierInvoiceException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public DuplicateSupplierInvoiceException(String message) {
    super(message);
  }
}
