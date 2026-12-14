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
import java.time.DayOfWeek;
import java.time.LocalTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Franja del horario semanal de un equipo (H47): día, hora de Canarias, duración e instalación.
 * Genera las sesiones de ese día de cada semana hasta el final de la temporada.
 */
@Entity
@Table(name = "training_schedules")
public class TrainingSchedule extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "team_id", nullable = false, updatable = false)
  private Team team;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id", nullable = false)
  private Venue venue;

  /** De 1 (lunes) a 7 (domingo), como ISO 8601: la columna es TINYINT UNSIGNED. */
  @JdbcTypeCode(SqlTypes.TINYINT)
  @Column(name = "day_of_week", nullable = false)
  private Integer dayOfWeek;

  /** Hora del reloj en Canarias (RNF-52). */
  @Column(name = "start_time", nullable = false)
  private LocalTime startTime;

  /** De 15 a 300: la columna es SMALLINT UNSIGNED. */
  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "duration_minutes", nullable = false)
  private Integer durationMinutes;

  protected TrainingSchedule() {}

  TrainingSchedule(
      Team team, Venue venue, DayOfWeek dayOfWeek, LocalTime startTime, int durationMinutes) {
    this.team = team;
    change(venue, dayOfWeek, startTime, durationMinutes);
  }

  void change(Venue venue, DayOfWeek dayOfWeek, LocalTime startTime, int durationMinutes) {
    this.venue = venue;
    this.dayOfWeek = dayOfWeek.getValue();
    this.startTime = startTime;
    this.durationMinutes = durationMinutes;
  }

  public Long getId() {
    return id;
  }

  public Team getTeam() {
    return team;
  }

  public Venue getVenue() {
    return venue;
  }

  public DayOfWeek getDayOfWeek() {
    return DayOfWeek.of(dayOfWeek);
  }

  public LocalTime getStartTime() {
    return startTime;
  }

  public int getDurationMinutes() {
    return durationMinutes;
  }
}
