package com.procureflow.payables.exception;

public class InvalidInvoiceStateException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public InvalidInvoiceStateException(String message) {
    super(message);
  }
}
