package com.procureflow.suppliers.entity;

import java.time.LocalDateTime;

import com.procureflow.enums.SupplierStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Le decimos que es una entidad de la tabla de la base de datos

@Entity

// Le damos un nombre a la base de datos, en este caso "suppliers"

@Table (name = "suppliers")

// Aplicamos lombok

@NoArgsConstructor
@Getter
@Setter

public class Supplier {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  // Los demas campos de la tabla de la base de datos

  // LIMITAMOS LONGITUD

  @Column(length = 150, nullable = false)
  private String name;

  // LE DAMOS UN NOMBRE , LONGITUD, QUE NO SEA NULL Y SEA UNICO

  @Column(name = "tax_id", length = 20, nullable = false, unique = true)
  private String taxId;

  @Column(length = 150, nullable = false)
  private String email;

  @Column(length = 20)
  private String phone;

  @Column(name = "payment_terms_days", nullable = false)
  private Integer paymentTermsDays;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  // Importamos el enum de SupplierStatus

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false)
  private SupplierStatus status;

}
