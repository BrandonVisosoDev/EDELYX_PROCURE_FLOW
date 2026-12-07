package com.procureflow.payables.exception;

public class PaymentNotFoundException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public PaymentNotFoundException(Long id) {
    super("Payment with ID " + id + " was not found.");
  }
}
