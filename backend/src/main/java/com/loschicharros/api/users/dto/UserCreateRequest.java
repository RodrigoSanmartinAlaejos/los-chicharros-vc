package com.loschicharros.api.users.dto;

import com.loschicharros.api.users.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Cuenta nueva para una persona adulta del club (contrato OpenAPI, {@code UserCreateRequest}). El
 * rol {@code GUARDIAN} no se pone a mano: lo dan las tutelas.
 *
 * @param personId persona de la cuenta
 * @param email email al que llega la invitación y con el que entrará
 * @param roles uno o más roles
 */
public record UserCreateRequest(
    @NotNull Long personId,
    @NotBlank @Email @Size(max = 254) String email,
    @NotEmpty Set<@NotNull Role> roles) {}
