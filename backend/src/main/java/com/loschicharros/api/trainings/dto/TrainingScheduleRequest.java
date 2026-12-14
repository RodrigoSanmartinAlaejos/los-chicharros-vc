package com.loschicharros.api.trainings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Añadir o cambiar una franja del horario (contrato OpenAPI, {@code TrainingScheduleRequest}; H47).
 *
 * @param dayOfWeek de 1 (lunes) a 7 (domingo)
 * @param startTime hora del reloj en Canarias, {@code HH:mm} (RNF-52)
 * @param durationMinutes de 15 a 300
 * @param venueId instalación
 */
public record TrainingScheduleRequest(
    @NotNull @Min(1) @Max(7) Integer dayOfWeek,
    @NotNull
        @Pattern(
            regexp = "^([01][0-9]|2[0-3]):[0-5][0-9]$",
            message = "debe tener el formato 18:00")
        String startTime,
    @NotNull @Min(15) @Max(300) Integer durationMinutes,
    @NotNull Long venueId) {}
