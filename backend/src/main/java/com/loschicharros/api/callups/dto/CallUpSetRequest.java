package com.loschicharros.api.callups.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Convocar o cambiar la convocatoria (contrato OpenAPI, {@code CallUpSetRequest}; H44).
 *
 * @param teamId equipo del club con el que se convoca: uno de los dos del partido
 * @param respondBy fecha límite, posterior a ahora y anterior al partido
 * @param personIds jugadores de la plantilla o de otros equipos del club de la temporada
 */
public record CallUpSetRequest(
    @NotNull Long teamId,
    @NotNull Instant respondBy,
    @NotEmpty @Size(max = 30) List<@NotNull Long> personIds) {}
