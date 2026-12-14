package com.loschicharros.api.trainings.dto;

import com.loschicharros.api.trainings.TrainingSchedule;
import com.loschicharros.api.venues.dto.VenueResponse;
import java.time.format.DateTimeFormatter;

/** Franja del horario semanal (contrato OpenAPI, {@code TrainingScheduleResponse}; H47). */
public record TrainingScheduleResponse(
    Long id,
    Long teamId,
    int dayOfWeek,
    String startTime,
    int durationMinutes,
    VenueResponse venue) {

  private static final DateTimeFormatter HOURS = DateTimeFormatter.ofPattern("HH:mm");

  public static TrainingScheduleResponse from(TrainingSchedule schedule) {
    return new TrainingScheduleResponse(
        schedule.getId(),
        schedule.getTeam().getId(),
        schedule.getDayOfWeek().getValue(),
        schedule.getStartTime().format(HOURS),
        schedule.getDurationMinutes(),
        VenueResponse.from(schedule.getVenue()));
  }
}
