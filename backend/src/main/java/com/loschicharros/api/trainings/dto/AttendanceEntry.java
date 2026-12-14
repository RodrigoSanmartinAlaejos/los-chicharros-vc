package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.people.dto.PublicPerson;

/**
 * Un jugador de la plantilla en la lista de un entrenamiento (contrato OpenAPI, {@code
 * AttendanceEntry}; H49).
 *
 * @param present si vino; {@code null} si aún no se ha pasado lista para él
 * @param absenceReason motivo de la ausencia, o {@code null}
 */
public record AttendanceEntry(
    PublicPerson person, Integer shirtNumber, Boolean present, String absenceReason) {}
