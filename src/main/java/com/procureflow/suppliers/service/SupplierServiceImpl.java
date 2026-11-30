package com.procureflow.suppliers.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.procureflow.enums.SupplierStatus;
import com.procureflow.shared.exception.DuplicateTaxIdException;
import com.procureflow.shared.exception.SupplierNotFoundException;
import com.procureflow.suppliers.dto.SupplierRequest;
import com.procureflow.suppliers.dto.SupplierResponse;
import com.procureflow.suppliers.entity.Supplier;
import com.procureflow.suppliers.repository.SupplierRepository;

@Service
public class SupplierServiceImpl implements SupplierService {

  private static final ZoneId MEXICO_ZONE = ZoneId.of("America/Mexico_City");

  // IMPORTAMOS SU REPOSITORY

  private final SupplierRepository supplierRepository;

  // CREAMOS SU CONSTRUCTOR

  public SupplierServiceImpl(SupplierRepository supplierRepository) {

    this.supplierRepository = supplierRepository;

  }

  // METODO CREAR

  @Override
  public SupplierResponse create(SupplierRequest request) {

    if (supplierRepository.existsByTaxId(request.taxId())) {

      throw new DuplicateTaxIdException(request.taxId());

    }

    // CREAMOS UN NUEVO OBJETO

    Supplier supplier = new Supplier();

    // CONSTRUIMOS EL OBJETO CON SETTER

    supplier.setName(request.name());
    supplier.setTaxId(request.taxId());
    supplier.setEmail(request.email());
    supplier.setPhone(request.phone());
    supplier.setPaymentTermsDays(request.paymentTermsDays());
    supplier.setStatus(SupplierStatus.ACTIVE);
    supplier.setCreatedAt(LocalDateTime.now(MEXICO_ZONE));
    supplier.setUpdatedAt(LocalDateTime.now(MEXICO_ZONE));

    // Guardamos nuestro objeto

    Supplier saved = supplierRepository.save(supplier);

    // MAPEAMOS ENTIDAD A DTO

    return toResponse(saved);

  }

  // METODO BUSCA Y MUESTRA X ELEMENTOS

  @Override
  public Page<SupplierResponse> findAll(Pageable pageable) {

    Page<Supplier> suppliers = supplierRepository.findAll(pageable);

    return suppliers.map(this::toResponse);

  }

  // METODO BUSCAR POR ID

  @Override

  public SupplierResponse findById(Long id) {

    Supplier supplier = supplierRepository.findById(id)
        .orElseThrow(() -> new SupplierNotFoundException(id));

    return toResponse(supplier);

  }

  // METODO ACTUALIZAR

  @Override
  public SupplierResponse update(Long id, SupplierRequest request) {

    Supplier supplier = supplierRepository.findById(id)
        .orElseThrow(() -> new SupplierNotFoundException(id));

    supplier.setName(request.name());
    supplier.setTaxId(request.taxId());
    supplier.setEmail(request.email());
    supplier.setPhone(request.phone());
    supplier.setPaymentTermsDays(request.paymentTermsDays());
    supplier.setUpdatedAt(LocalDateTime.now(MEXICO_ZONE));

    Supplier updated = supplierRepository.save(supplier);

    return toResponse(updated);
  }

  // MAPEO DE DTO A ENTITY GENERAL

  private SupplierResponse toResponse(Supplier supplier) {
    return new SupplierResponse(
        supplier.getId(),
        supplier.getName(),
        supplier.getTaxId(),
        supplier.getEmail(),
        supplier.getPhone(),
        supplier.getPaymentTermsDays(),
        supplier.getStatus(),
        supplier.getCreatedAt(),
        supplier.getUpdatedAt());
  }

  @Override
  public void deactivate(Long id) {

    Supplier supplier = supplierRepository.findById(id)
        .orElseThrow(() -> new SupplierNotFoundException(id));

    supplier.setStatus(SupplierStatus.INACTIVE);
    supplier.setUpdatedAt(LocalDateTime.now(MEXICO_ZONE));

    supplierRepository.save(supplier);
  }

}
