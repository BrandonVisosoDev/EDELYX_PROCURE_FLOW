package com.procureflow.suppliers.entity;

import java.time.LocalDateTime;

import com.procureflow.enums.SupplierStatus;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Le decimos que es una entidad de la tabla de la base de datos

@Entity

// Le damos un nombre a la base de datos, en este caso "suppliers"

@Table (name = "suppliers")

// Aplicamos lombok

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter

public class Supplier {

  @Id
  private Long id;

  // Los demas campos de la tabla de la base de datos

  private String name;
  private String taxId;
  private String email;
  private String phone;
  private Integer paymentTermsDays;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  // Importamos el enum de SupplierStatus

  @Enumerated(EnumType.STRING)
  private SupplierStatus status;

}
