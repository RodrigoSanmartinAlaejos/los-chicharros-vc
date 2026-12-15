package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.dto.TeamSummary;
import com.loschicharros.api.trainings.Attendance;
import java.time.Instant;

/**
 * Una fila de mi asistencia o de la de un menor a mi cargo en la exportación de mis datos (contrato
 * OpenAPI, {@code ExportedAttendance}; T22, RNF-20, RNF-49).
 *
 * @param person quién
 * @param team el equipo del entrenamiento
 * @param startsAt cuándo empezó el entrenamiento
 * @param present si asistió
 * @param absenceReason el motivo de la ausencia, si lo hay
 */
public record ExportedAttendance(
    PublicPerson person,
    TeamSummary team,
    Instant startsAt,
    boolean present,
    String absenceReason) {

  public static ExportedAttendance from(Attendance attendance) {
    var session = attendance.getSession();
    return new ExportedAttendance(
        PublicPerson.from(attendance.getPerson()),
        TeamSummary.from(session.getTeam()),
        session.getStartsAt(),
        attendance.isPresent(),
        attendance.getAbsenceReason());
  }
}
