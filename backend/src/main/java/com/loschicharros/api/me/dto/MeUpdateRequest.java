package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.Phone;
import jakarta.validation.constraints.NotNull;

/**
 * Lo que cada uno cambia de su persona (contrato OpenAPI, {@code MeUpdateRequest}, H29). El email
 * solo lo cambia el administrador.
 *
 * @param phone teléfono; vacío o nulo lo borra
 * @param imageConsent si da su consentimiento para que se publique su foto
 */
public record MeUpdateRequest(@Phone String phone, @NotNull Boolean imageConsent) {}
