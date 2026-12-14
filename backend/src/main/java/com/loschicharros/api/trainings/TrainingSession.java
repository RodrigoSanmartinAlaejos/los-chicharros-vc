package com.loschicharros.api.trainings;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.venues.Venue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Un entrenamiento concreto de un equipo (H47): lo genera una franja del horario, o es suelto (sin
 * franja). Se guarda en UTC; la hora de Canarias sale de la franja al generarlo (RNF-52).
 */
@Entity
@Table(name = "training_sessions")
public class TrainingSession extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "team_id", nullable = false, updatable = false)
  private Team team;

  /** Franja que la generó; {@code null} si es suelta o se separó del horario. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "schedule_id")
  private TrainingSchedule schedule;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id", nullable = false)
  private Venue venue;

  @Column(name = "starts_at", nullable = false)
  private Instant startsAt;

  /** De 15 a 300: la columna es SMALLINT UNSIGNED. */
  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "duration_minutes", nullable = false)
  private Integer durationMinutes;

  @Column(nullable = false)
  private boolean cancelled;

  /** Cuándo se pasó lista por primera vez (H49); {@code null} si aún no. */
  @Column(name = "attendance_taken_at")
  private Instant attendanceTakenAt;

  protected TrainingSession() {}

  /** Sesión de una franja del horario, en el instante que le toca. */
  static TrainingSession of(TrainingSchedule schedule, Instant startsAt) {
    var session = new TrainingSession();
    session.team = schedule.getTeam();
    session.schedule = schedule;
    session.venue = schedule.getVenue();
    session.startsAt = startsAt;
    session.durationMinutes = schedule.getDurationMinutes();
    return session;
  }

  /** Entrenamiento suelto de un equipo, sin franja (H48). */
  static TrainingSession loose(Team team, Venue venue, Instant startsAt, int durationMinutes) {
    var session = new TrainingSession();
    session.team = team;
    session.venue = venue;
    session.startsAt = startsAt;
    session.durationMinutes = durationMinutes;
    return session;
  }

  /**
   * Lo mueve, le cambia la duración o la instalación (lo que no es {@code null}), y lo separa del
   * horario para que cambiar la franja no lo rehaga (H48).
   */
  void move(Instant startsAt, Integer durationMinutes, Venue venue) {
    if (startsAt != null) {
      this.startsAt = startsAt;
    }
    if (durationMinutes != null) {
      this.durationMinutes = durationMinutes;
    }
    if (venue != null) {
      this.venue = venue;
    }
    this.schedule = null;
  }

  /** Lo cancela o lo reactiva; también lo separa del horario (H48). */
  void setCancelled(boolean cancelled) {
    this.cancelled = cancelled;
    this.schedule = null;
  }

  /** Anota cuándo se pasó lista, solo la primera vez (H49). */
  void markAttendanceTaken(Instant now) {
    if (attendanceTakenAt == null) {
      attendanceTakenAt = now;
    }
  }

  public Long getId() {
    return id;
  }

  public Team getTeam() {
    return team;
  }

  public TrainingSchedule getSchedule() {
    return schedule;
  }

  public Venue getVenue() {
    return venue;
  }

  public Instant getStartsAt() {
    return startsAt;
  }

  public int getDurationMinutes() {
    return durationMinutes;
  }

  public boolean isCancelled() {
    return cancelled;
  }

  public Instant getAttendanceTakenAt() {
    return attendanceTakenAt;
  }
}
