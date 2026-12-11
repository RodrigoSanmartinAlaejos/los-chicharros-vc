package com.loschicharros.api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Pedir la recuperación de la contraseña (contrato OpenAPI, {@code PasswordResetRequest}). */
public record PasswordResetRequest(@NotBlank @Email @Size(max = 254) String email) {

  /** Sin el email, para que nunca acabe en un log. */
  @Override
  public String toString() {
    return "PasswordResetRequest[]";
  }
}
