package com.loschicharros.api.trainings;

import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.teams.Coaching;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.trainings.dto.TrainingScheduleRequest;
import com.loschicharros.api.trainings.dto.TrainingScheduleResponse;
import com.loschicharros.api.trainings.dto.TrainingSessionPatchRequest;
import com.loschicharros.api.trainings.dto.TrainingSessionRequest;
import com.loschicharros.api.trainings.dto.TrainingSessionResponse;
import com.loschicharros.api.venues.Venue;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Horario semanal de entrenamientos (H47). El entrenador del equipo, la coordinación o la
 * administración añaden, cambian o quitan franjas; cada franja genera sus entrenamientos desde hoy
 * hasta el final de la temporada. Cambiar o quitar una franja rehace o borra solo los
 * entrenamientos que aún no han empezado y no tienen la lista pasada; los demás no cambian. No se
 * comprueba si la instalación está ocupada: un pabellón puede tener varios equipos a la vez (el
 * usuario, 2026-12-14).
 */
@Service
@Transactional(readOnly = true)
public class TrainingService {

  private static final String TEAM = "equipo";
  private static final String SCHEDULE = "franja del horario";
  private static final String SESSION = "entrenamiento";
  private static final String STARTS_AT = "startsAt";
  private static final String[] MANAGERS = {Roles.COORDINATOR, Roles.ADMIN};

  /** Sin {@code to}, hasta un año después de {@code from}: más que cualquier temporada. */
  private static final int DEFAULT_DAYS = 366;

  private final TrainingScheduleRepository schedules;
  private final TrainingSessionRepository sessions;
  private final Coaching coaching;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  TrainingService(
      TrainingScheduleRepository schedules,
      TrainingSessionRepository sessions,
      Coaching coaching,
      EntityManager entityManager) {
    this(schedules, sessions, coaching, entityManager, Clock.systemUTC());
  }

  TrainingService(
      TrainingScheduleRepository schedules,
      TrainingSessionRepository sessions,
      Coaching coaching,
      EntityManager entityManager,
      Clock clock) {
    this.schedules = schedules;
    this.sessions = sessions;
    this.coaching = coaching;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * El horario semanal de un equipo del club, por día y hora.
   *
   * @throws ResourceNotFoundException si el equipo no existe o no es del club
   * @throws org.springframework.security.access.AccessDeniedException si es entrenador y no lo
   *     entrena
   */
  public List<TrainingScheduleResponse> schedule(Long teamId) {
    clubTeam(teamId);
    return schedules.findByTeam(teamId).stream().map(TrainingScheduleResponse::from).toList();
  }

  /**
   * Añade una franja y genera sus entrenamientos desde hoy hasta el final de la temporada.
   *
   * @throws ResourceNotFoundException si el equipo no existe o no es del club
   * @throws InvalidFieldException si la instalación no existe
   */
  @Transactional
  public TrainingScheduleResponse add(Long teamId, TrainingScheduleRequest request) {
    var team = clubTeam(teamId);
    var schedule =
        schedules.save(
            new TrainingSchedule(
                team,
                venue(request.venueId()),
                DayOfWeek.of(request.dayOfWeek()),
                LocalTime.parse(request.startTime()),
                request.durationMinutes()));
    generate(schedule);
    return TrainingScheduleResponse.from(schedule);
  }

  /**
   * Cambia una franja y rehace sus entrenamientos que aún no han empezado y no tienen la lista
   * pasada; los pasados no cambian.
   *
   * @throws ResourceNotFoundException si la franja no existe
   * @throws InvalidFieldException si la instalación no existe
   */
  @Transactional
  public TrainingScheduleResponse change(Long scheduleId, TrainingScheduleRequest request) {
    var schedule = ownSchedule(scheduleId);
    var venue = venue(request.venueId());
    sessions.deleteFutureOf(scheduleId, clock.instant());
    schedule = ownSchedule(scheduleId);
    schedule.change(
        venue,
        DayOfWeek.of(request.dayOfWeek()),
        LocalTime.parse(request.startTime()),
        request.durationMinutes());
    generate(schedule);
    return TrainingScheduleResponse.from(schedule);
  }

  /**
   * Quita una franja: borra sus entrenamientos que aún no han empezado y no tienen la lista pasada;
   * los demás se quedan como sueltos.
   *
   * @throws ResourceNotFoundException si la franja no existe
   */
  @Transactional
  public void remove(Long scheduleId) {
    ownSchedule(scheduleId);
    sessions.deleteFutureOf(scheduleId, clock.instant());
    schedules.delete(ownSchedule(scheduleId));
  }

  /**
   * Entrenamientos de un equipo del club entre dos días de Canarias (incluidos), por fecha; sin
   * {@code from}, desde hoy.
   *
   * @throws InvalidFieldException si {@code to} es anterior a {@code from}
   */
  public List<TrainingSessionResponse> trainings(Long teamId, LocalDate from, LocalDate to) {
    clubTeam(teamId);
    var first = from != null ? from : ClubTime.dayOf(clock.instant());
    var last = to != null ? to : first.plusDays(DEFAULT_DAYS);
    if (last.isBefore(first)) {
      throw new InvalidFieldException("to", "No puede ser anterior a from");
    }
    return sessions
        .findByTeamBetween(teamId, ClubTime.startOf(first), ClubTime.startOf(last.plusDays(1)))
        .stream()
        .map(TrainingSessionResponse::from)
        .toList();
  }

  /**
   * Añade un entrenamiento suelto, fuera del horario (H48).
   *
   * @throws ResourceNotFoundException si el equipo no existe o no es del club
   * @throws InvalidFieldException si el inicio ya pasó o cae fuera de la temporada, o si la
   *     instalación no existe
   */
  @Transactional
  public TrainingSessionResponse addLoose(Long teamId, TrainingSessionRequest request) {
    var team = clubTeam(teamId);
    var venue = venue(request.venueId());
    checkStart(team, request.startsAt());
    var session =
        sessions.save(
            TrainingSession.loose(team, venue, request.startsAt(), request.durationMinutes()));
    return TrainingSessionResponse.from(session);
  }

  /**
   * Mueve, cancela o reactiva un entrenamiento (H48); lo que no llega no cambia. Cualquier cambio
   * lo separa del horario. Uno con la lista pasada se puede cancelar o reactivar, pero no mover (el
   * usuario, 2026-12-14).
   *
   * @throws ResourceNotFoundException si el entrenamiento no existe
   * @throws ConflictException si se mueve y ya tiene la lista pasada
   * @throws InvalidFieldException si el inicio nuevo ya pasó o cae fuera de la temporada, o si la
   *     instalación no existe
   */
  @Transactional
  public TrainingSessionResponse change(Long sessionId, TrainingSessionPatchRequest request) {
    var session =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new ResourceNotFoundException(SESSION, sessionId));
    coaching.requireTeam(session.getTeam().getId(), MANAGERS);
    if (request.moves()) {
      if (session.getAttendanceTakenAt() != null) {
        throw new ConflictException(
            "Este entrenamiento ya tiene la lista pasada: no se puede mover, solo cancelar");
      }
      var venue = request.venueId() == null ? null : venue(request.venueId());
      if (request.startsAt() != null) {
        checkStart(session.getTeam(), request.startsAt());
      }
      session.move(request.startsAt(), request.durationMinutes(), venue);
    }
    if (request.cancelled() != null) {
      session.setCancelled(request.cancelled());
    }
    return TrainingSessionResponse.from(sessions.saveAndFlush(session));
  }

  /** El inicio de un entrenamiento movido o suelto: no puede haber pasado y cae en la temporada. */
  private void checkStart(Team team, Instant startsAt) {
    if (!startsAt.isAfter(clock.instant())) {
      throw new InvalidFieldException(STARTS_AT, "Tiene que ser una fecha futura");
    }
    var season = team.getSeason();
    var day = ClubTime.dayOf(startsAt);
    if (day.isBefore(season.getStartDate()) || day.isAfter(season.getEndDate())) {
      throw new InvalidFieldException(
          STARTS_AT, "Tiene que caer dentro de la temporada " + season.getName());
    }
  }

  /** Genera los entrenamientos de la franja que aún no han empezado y que todavía no tiene. */
  private void generate(TrainingSchedule schedule) {
    var season = schedule.getTeam().getSeason();
    var kept = new HashSet<>(sessions.findStartsBySchedule(schedule.getId()));
    var news =
        TrainingCalendar.startsBetween(
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                clock.instant(),
                season.getStartDate(),
                season.getEndDate())
            .stream()
            .filter(start -> !kept.contains(start))
            .map(start -> TrainingSession.of(schedule, start))
            .toList();
    sessions.saveAll(news);
  }

  /** Equipo del club de la ruta, si quien llama lo entrena o es de la coordinación o admin. */
  private Team clubTeam(Long teamId) {
    var team = entityManager.find(Team.class, teamId);
    if (team == null) {
      throw new ResourceNotFoundException(TEAM, teamId);
    }
    coaching.requireTeam(teamId, MANAGERS);
    if (!team.isOwnClub()) {
      throw new ResourceNotFoundException("Los equipos rivales no tienen entrenamientos");
    }
    return team;
  }

  /** Franja de la ruta, si quien llama entrena su equipo o es de la coordinación o admin. */
  private TrainingSchedule ownSchedule(Long scheduleId) {
    var schedule =
        schedules
            .findById(scheduleId)
            .orElseThrow(() -> new ResourceNotFoundException(SCHEDULE, scheduleId));
    coaching.requireTeam(schedule.getTeam().getId(), MANAGERS);
    return schedule;
  }

  private Venue venue(Long venueId) {
    var venue = entityManager.find(Venue.class, venueId);
    if (venue == null) {
      throw new InvalidFieldException("venueId", "La instalación no existe");
    }
    return venue;
  }
}
