package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.dto.TeamSummary;

/**
 * Mi asistencia o la de un menor a mi cargo en un equipo (contrato OpenAPI, {@code MyAttendance};
 * H51). Nunca la de otros (RNF-49).
 *
 * @param mine si es la mía y no la de un menor
 */
public record MyAttendance(
    PublicPerson person, boolean mine, TeamSummary team, AttendanceRate attendance) {}
