package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.people.dto.PublicPerson;

/**
 * Asistencia y convocatorias de un jugador de la plantilla (contrato OpenAPI, {@code PlayerStats};
 * H50).
 *
 * @param callUps convocatorias con este equipo
 * @param callUpsAccepted de ellas, respondidas con «asisto»
 */
public record PlayerStats(
    PublicPerson person,
    Integer shirtNumber,
    AttendanceRate attendance,
    long callUps,
    long callUpsAccepted) {}
