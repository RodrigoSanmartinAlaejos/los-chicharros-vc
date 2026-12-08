package com.loschicharros.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cambiar la contraseña desde el perfil (contrato OpenAPI, {@code PasswordChangeRequest}, H29): la
 * actual y la nueva, de 12 a 128 caracteres (RNF-39).
 */
public record PasswordChangeRequest(
    @NotBlank @Size(max = 128) String currentPassword,
    @NotBlank
        @Size(
            min = 12,
            max = 128,
            message = "La contraseña tiene que tener entre 12 y 128 caracteres")
        String newPassword) {

  /** Sin las contraseñas, para que nunca acaben en un log. */
  @Override
  public String toString() {
    return "PasswordChangeRequest[]";
  }
}
