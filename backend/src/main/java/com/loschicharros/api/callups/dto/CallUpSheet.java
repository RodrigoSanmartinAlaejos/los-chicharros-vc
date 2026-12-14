package com.loschicharros.api.callups.dto;

import com.loschicharros.api.teams.dto.TeamSummary;
import java.time.Instant;
import java.util.List;

/**
 * Convocatoria de un partido (contrato OpenAPI, {@code CallUpSheet}; H44, H46): el equipo con el
 * que se convoca, la fecha límite, el recuento y una fila por convocado. Sin convocatoria, el
 * equipo y la fecha son {@code null}, el recuento es 0 y no hay filas.
 */
public record CallUpSheet(
    Long matchId,
    TeamSummary team,
    Instant respondBy,
    int attending,
    int notAttending,
    int pending,
    List<CallUpEntry> entries) {}
