package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.trainings.TrainingSession;
import com.loschicharros.api.venues.dto.VenueResponse;
import java.time.Instant;

/**
 * Un entrenamiento (contrato OpenAPI, {@code TrainingSessionResponse}; H47).
 *
 * @param scheduleId franja que lo generó, o {@code null} si es suelto
 * @param fromSchedule {@code true} si lo generó el horario y no se ha tocado
 * @param attendanceTaken si ya se pasó lista (H49)
 */
public record TrainingSessionResponse(
    Long id,
    Long teamId,
    Long scheduleId,
    Instant startsAt,
    int durationMinutes,
    VenueResponse venue,
    boolean cancelled,
    boolean fromSchedule,
    boolean attendanceTaken) {

  public static TrainingSessionResponse from(TrainingSession session) {
    var schedule = session.getSchedule();
    return new TrainingSessionResponse(
        session.getId(),
        session.getTeam().getId(),
        schedule == null ? null : schedule.getId(),
        session.getStartsAt(),
        session.getDurationMinutes(),
        VenueResponse.from(session.getVenue()),
        session.isCancelled(),
        schedule != null,
        session.getAttendanceTakenAt() != null);
  }
}
