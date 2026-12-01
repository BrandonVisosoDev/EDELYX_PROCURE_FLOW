package com.procureflow.suppliers.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.procureflow.suppliers.dto.SupplierRequest;
import com.procureflow.suppliers.dto.SupplierResponse;
import com.procureflow.suppliers.service.SupplierService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Proveedores", description = "Operaciones CRUD sobre proveedores")
@RestController

@RequestMapping("api/suppliers")

public class SupplierController {

  private final SupplierService supplierService;

  public SupplierController(SupplierService supplierService) {
    this.supplierService = supplierService;
  }

  // 201 CREADO
  @Operation(summary = "Crear un proveedor", description = "Registra un nuevo proveedor con status ACTIVE")
  @PostMapping
  public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest request) {

    SupplierResponse response = supplierService.create(request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);

  }

  // 200 OK
  @Operation(summary = "Obtener todos los proveedores", description = "Retorna una lista de proveedores con status ACTIVE")
  @GetMapping
  public ResponseEntity<Page<SupplierResponse>> findAll(

      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    Pageable pageable = PageRequest.of(page, size);

    Page<SupplierResponse> response = supplierService.findAll(pageable);

    return ResponseEntity.ok(response);

  }

  // 200 OK
  @Operation(summary = "Obtener un proveedor por ID", description = "Retorna un proveedor específico por su ID")
  @GetMapping("/{id}")
  public ResponseEntity<SupplierResponse> findById(@PathVariable Long id) {

    SupplierResponse response = supplierService.findById(id);

    return ResponseEntity.ok(response);

  }

  // 200 OK
  @Operation(summary = "Actualizar un proveedor", description = "Actualiza la información de un proveedor existente")
  @PutMapping("/{id}")
  public ResponseEntity<SupplierResponse> update(

      @PathVariable Long id,
      @Valid @RequestBody SupplierRequest request) {

    SupplierResponse response = supplierService.update(id, request);

    return ResponseEntity.ok(response);

  }

  // 204 NO CONTENT
  @Operation(summary = "Desactivar un proveedor", description = "Desactiva un proveedor existente")
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deactivate(@PathVariable Long id) {

    supplierService.deactivate(id);

    return ResponseEntity.noContent().build();

  }

}
