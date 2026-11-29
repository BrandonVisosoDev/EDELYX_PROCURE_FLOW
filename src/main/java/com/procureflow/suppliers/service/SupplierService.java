package com.procureflow.suppliers.service;

import org.springframework.data.domain.Page;
import org.springframework.boot.data.autoconfigure.web.DataWebProperties.Pageable;


import com.procureflow.suppliers.dto.SupplierRequest;
import com.procureflow.suppliers.dto.SupplierResponse;

public interface SupplierService {

  // CREAR

  SupplierResponse create(SupplierRequest request);

  // BUSCAR CON NUMERO DE ELEMENTOS

  Page<SupplierResponse> findAll(Pageable pageable);

  // Buscar por ID

  SupplierResponse findById(Long id);

  // ACTUALIZAR

  SupplierResponse update(Long id, SupplierRequest request);

  // BORRADO LOGICO (DESACTIVADO)

  void deactivate(Long id);



}
