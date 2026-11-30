package com.procureflow.shared.exception;

public class SupplierNotFoundException extends RuntimeException {

  public SupplierNotFoundException(Long id) {
        super("Proveedor no encontrado: " + id);
    }

}
