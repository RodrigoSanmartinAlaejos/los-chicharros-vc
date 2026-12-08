package com.loschicharros.api.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Cambios en una cuenta (contrato OpenAPI, {@code UserPatchRequest}): lo que llegue a {@code null}
 * no cambia, pero tiene que llegar algo (H26).
 *
 * @param active {@code false} para desactivarla, {@code true} para volver a activarla
 * @param email email nuevo con el que entrará
 */
public record UserPatchRequest(Boolean active, @Email @Size(max = 254) String email) {}
