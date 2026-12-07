package com.procureflow.payables.exception;

public class InvalidInvoiceDataException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public InvalidInvoiceDataException(String message) {
    super(message);
  }
}
