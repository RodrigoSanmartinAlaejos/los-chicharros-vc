package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.Phone;
import jakarta.validation.constraints.NotNull;

/**
 * Lo que el tutor cambia de un menor a su cargo (contrato OpenAPI, {@code DependantUpdateRequest},
 * H32): el teléfono de contacto y el consentimiento de imagen. El nombre, la fecha y los equipos
 * los cambia la coordinación.
 *
 * @param phone teléfono; vacío o nulo lo borra
 * @param imageConsent si da su consentimiento para que se publique la foto del menor
 */
public record DependantUpdateRequest(@Phone String phone, @NotNull Boolean imageConsent) {}
