package com.loschicharros.api.trainings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Añadir un entrenamiento suelto, fuera del horario (contrato OpenAPI, {@code
 * TrainingSessionRequest}; H48).
 *
 * @param startsAt inicio, en UTC
 * @param durationMinutes de 15 a 300
 * @param venueId instalación
 */
public record TrainingSessionRequest(
    @NotNull Instant startsAt,
    @NotNull @Min(15) @Max(300) Integer durationMinutes,
    @NotNull Long venueId) {}
