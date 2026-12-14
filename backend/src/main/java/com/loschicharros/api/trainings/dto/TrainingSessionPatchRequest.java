package com.loschicharros.api.trainings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/**
 * Mover o cancelar un entrenamiento (contrato OpenAPI, {@code TrainingSessionPatchRequest}; H48).
 * Lo que no llega no cambia.
 *
 * @param startsAt inicio nuevo, en UTC
 * @param durationMinutes de 15 a 300
 * @param venueId instalación nueva
 * @param cancelled {@code true} para cancelarlo, {@code false} para reactivarlo
 */
public record TrainingSessionPatchRequest(
    Instant startsAt, @Min(15) @Max(300) Integer durationMinutes, Long venueId, Boolean cancelled) {

  /** Si cambia cuándo, cuánto dura o dónde: mover un entrenamiento con lista pasada da 409. */
  public boolean moves() {
    return startsAt != null || durationMinutes != null || venueId != null;
  }
}
