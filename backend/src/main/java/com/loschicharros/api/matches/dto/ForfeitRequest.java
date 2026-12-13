package com.loschicharros.api.matches.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Incomparecencia (contrato OpenAPI, {@code ForfeitRequest}, H41): el equipo que no se presentó, el
 * local o el visitante.
 */
public record ForfeitRequest(@NotNull Long forfeitedTeamId) {}
