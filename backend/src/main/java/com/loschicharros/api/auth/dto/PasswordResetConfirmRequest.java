package com.loschicharros.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Poner una contraseña nueva desde el enlace del email (contrato OpenAPI, {@code
 * PasswordResetConfirmRequest}): el token y la contraseña, de 12 a 128 caracteres (RNF-39).
 */
public record PasswordResetConfirmRequest(
    @NotBlank @Size(max = 100) String token,
    @NotBlank
        @Size(
            min = 12,
            max = 128,
            message = "La contraseña tiene que tener entre 12 y 128 caracteres")
        String password) {

  /** Sin el token ni la contraseña, para que nunca acaben en un log. */
  @Override
  public String toString() {
    return "PasswordResetConfirmRequest[]";
  }
}
