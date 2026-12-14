package com.loschicharros.api.callups.dto;

import com.loschicharros.api.callups.CallUpResponseValue;
import com.loschicharros.api.people.dto.GuardianContact;
import com.loschicharros.api.people.dto.PersonResponse;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.time.Instant;
import java.util.List;

/**
 * Fila de la convocatoria para el entrenador (contrato OpenAPI, {@code CallUpEntry}; H44, H46). El
 * teléfono de un convocado de otro equipo (y el de sus tutores) solo llega hasta el inicio del
 * partido; después, {@code null} (RNF-50).
 *
 * @param fromOtherTeam si viene de otro equipo del club
 * @param originTeam su equipo, si viene de otro
 * @param shirtNumber su dorsal en el equipo que convoca o, si viene de otro, en el suyo
 * @param guardians vacía si es adulto
 */
public record CallUpEntry(
    Long id,
    PersonResponse person,
    boolean fromOtherTeam,
    TeamSummary originTeam,
    Integer shirtNumber,
    CallUpResponseValue response,
    String comment,
    Instant respondedAt,
    List<GuardianContact> guardians) {}
