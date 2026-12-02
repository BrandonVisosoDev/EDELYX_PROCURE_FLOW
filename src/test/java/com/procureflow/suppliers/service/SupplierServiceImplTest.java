package com.procureflow.suppliers.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.procureflow.shared.exception.DuplicateTaxIdException;
import com.procureflow.shared.exception.SupplierNotFoundException;
import com.procureflow.suppliers.repository.SupplierRepository;
import com.procureflow.enums.SupplierStatus;
import com.procureflow.suppliers.dto.SupplierRequest;
import com.procureflow.suppliers.dto.SupplierResponse;
import com.procureflow.suppliers.entity.Supplier;
import org.junit.jupiter.api.BeforeEach;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias de de Supplier Service")

class SupplierServiceImplTest {

  @Mock
  private SupplierRepository supplierRepository;

  @InjectMocks
  private SupplierServiceImpl supplierService;

  private SupplierRequest supplierRequest;
  private Supplier supplier;

  @BeforeEach
  void setUp() {

    supplierRequest = new SupplierRequest(
        "Proveedora Industrial del Centro",
        "PIC010101AAA",
        "contacto@proveedoraindustrial.com",
        "7771234567",
        30);

    supplier = new Supplier();
    supplier.setId(1L);
    supplier.setName("Proveedora Industrial del Centro");
    supplier.setTaxId("PIC010101AAA");
    supplier.setEmail("contacto@proveedoraindustrial.com");
    supplier.setPhone("7771234567");
    supplier.setPaymentTermsDays(30);
    supplier.setStatus(SupplierStatus.ACTIVE);
    supplier.setCreatedAt(LocalDateTime.now());
    supplier.setUpdatedAt(LocalDateTime.now());

  }

  @Test
  @DisplayName("Debería crear un proveedor correctamente")
  void testCreateProveedor() {

    when(supplierRepository.existsByTaxId(supplierRequest.taxId())).thenReturn(false);
    when(supplierRepository.save(any(Supplier.class))).thenReturn(supplier);

    SupplierResponse response = supplierService.create(supplierRequest);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals("Proveedora Industrial del Centro", response.name());
    assertEquals("PIC010101AAA", response.taxId());
    verify(supplierRepository, times(1)).save(any(Supplier.class));

  }

  @Test
  @DisplayName("Crear un proveedor con Tax ID existente debería lanzar una excepción: DuplicateTaxIdException")
  void testCreateProveedorWithDuplicateTaxId() {

    when(supplierRepository.existsByTaxId(supplierRequest.taxId())).thenReturn(true);

    DuplicateTaxIdException ex = assertThrows(DuplicateTaxIdException.class, () -> {
      supplierService.create(supplierRequest);
    });

    assertTrue(ex.getMessage().contains("Ya existe un proveedor con ese taxId: "));
    verify(supplierRepository, never()).save(any(Supplier.class));

  }

  @Test
  @DisplayName("Buscar un proveedor por ID y devolver su respuesta y si no existe lanzar una excepcion de: SupplierNotFoundException")
  void testGetProveedorById() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    SupplierResponse response = supplierService.findById(1L);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals("Proveedora Industrial del Centro", response.name());
    assertEquals("PIC010101AAA", response.taxId());
    verify(supplierRepository, times(1)).findById(1L);

  }

  @Test
  @DisplayName("Buscar un proveedor por ID inexistente debería lanzar SupplierNotFoundException")
  void testGetProveedorByIdNotFound() {
    assertThrowsNotFound(() -> supplierService.findById(99L));
  }

  @Test
  @DisplayName("Actualizar un proveedor por ID y verificar que sus datos se actualicen correctamente")
  void testUpdateProveedorById() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
    when(supplierRepository.save(any(Supplier.class))).thenReturn(supplier);

    SupplierRequest updateRequest = new SupplierRequest(
        "Proveedora Industrial del Sur",
        "PIC010101AAA",
        "contacto@proveedoraindustrial.com",
        "7771234567",
        30);

    SupplierResponse response = supplierService.update(1L, updateRequest);

    assertNotNull(response);
    assertEquals("Proveedora Industrial del Sur", response.name());
    verify(supplierRepository, times(1)).findById(1L);
    verify(supplierRepository, times(1)).save(any(Supplier.class));

  }

  @Test
  @DisplayName("Actualizar un proveedor con Tax ID existente en otro proveedor debería lanzar DuplicateTaxIdException")
  void testUpdateProveedorWithDuplicateTaxId() {

    SupplierRequest updateRequest = new SupplierRequest(
        "Proveedora Industrial del Sur",
        "OTRO010101BBB",
        "contacto@proveedoraindustrial.com",
        "7771234567",
        30);

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
    when(supplierRepository.existsByTaxId("OTRO010101BBB")).thenReturn(true);

    DuplicateTaxIdException ex = assertThrows(DuplicateTaxIdException.class, () -> {
      supplierService.update(1L, updateRequest);
    });

    assertTrue(ex.getMessage().contains("Ya existe un proveedor con ese taxId: OTRO010101BBB"));
    verify(supplierRepository, never()).save(any(Supplier.class));

  }

  @Test
  @DisplayName("Listar proveedores paginados debería devolver Page de SupplierResponse")
  void testFindAllProveedores() {

    Pageable pageable = PageRequest.of(0, 10);
    Page<Supplier> page = new PageImpl<>(List.of(supplier), pageable, 1);

    when(supplierRepository.findAll(pageable)).thenReturn(page);

    Page<SupplierResponse> response = supplierService.findAll(pageable);

    assertNotNull(response);
    assertEquals(1, response.getTotalElements());
    assertEquals(1, response.getContent().size());
    assertEquals("Proveedora Industrial del Centro", response.getContent().get(0).name());
    verify(supplierRepository, times(1)).findAll(pageable);

  }

  @Test
  @DisplayName("Desactivar proveedor por ID y verificar que su estado sea INACTIVE")
  void testDeactivateProveedorById() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    supplierService.deactivate(1L);

    assertEquals(SupplierStatus.INACTIVE, supplier.getStatus());
    verify(supplierRepository, times(1)).findById(1L);

  }

  @Test
  @DisplayName("Actualizar un proveedor por ID inexistente debería lanzar SupplierNotFoundException")
  void testUpdateProveedorByIdNotFound() {
    assertThrowsNotFound(() -> supplierService.update(99L, supplierRequest));
  }

  @Test
  @DisplayName("Desactivar un proveedor por ID inexistente debería lanzar SupplierNotFoundException")
  void testDeactivateProveedorByIdNotFound() {
    assertThrowsNotFound(() -> supplierService.deactivate(99L));
  }

  private void assertThrowsNotFound(Executable action) {
    when(supplierRepository.findById(99L)).thenReturn(Optional.empty());
    SupplierNotFoundException ex = assertThrows(SupplierNotFoundException.class, action);
    assertTrue(ex.getMessage().contains("Proveedor no encontrado: 99"));
    verify(supplierRepository, times(1)).findById(99L);
  }

}
