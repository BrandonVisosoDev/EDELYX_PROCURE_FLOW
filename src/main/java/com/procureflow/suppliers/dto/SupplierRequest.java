package com.procureflow.suppliers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SupplierRequest(

  @NotBlank String name,
  @NotBlank String taxId,
  @NotBlank @Email String email,
  String phone,
  @NotNull @Positive Integer paymentTermsDays

) {}
