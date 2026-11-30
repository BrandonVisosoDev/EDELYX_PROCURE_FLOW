package com.procureflow.shared.exception;

public class DuplicateTaxIdException extends RuntimeException {

  public DuplicateTaxIdException(String taxId) {
        super("Ya existe un proveedor con ese taxId: " + taxId);
    }

}
