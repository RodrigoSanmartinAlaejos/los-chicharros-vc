package com.loschicharros.api.standings;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.competitions.Competition;
import com.loschicharros.api.teams.Team;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Fila de la clasificación de una competición: un equipo con sus puntos, partidos y sets. Desde H39
 * es una caché que {@link StandingService} regenera entera con los partidos; nadie la edita. Las
 * columnas de recuentos son SMALLINT (los puntos pueden ser negativos por sanciones).
 */
@Entity
@Table(name = "standings")
public class Standing extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "competition_id")
  private Competition competition;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "team_id")
  private Team team;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(nullable = false)
  private int points;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(nullable = false)
  private int played;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(nullable = false)
  private int won;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(nullable = false)
  private int lost;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "sets_won", nullable = false)
  private int setsWon;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "sets_lost", nullable = false)
  private int setsLost;

  @Column(name = "game_points_won", nullable = false)
  private int gamePointsWon;

  @Column(name = "game_points_lost", nullable = false)
  private int gamePointsLost;

  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(name = "penalty_points", nullable = false)
  private int penaltyPoints;

  /** Puesto tras los desempates; los empatados sin resolver comparten puesto. */
  @JdbcTypeCode(SqlTypes.SMALLINT)
  @Column(nullable = false)
  private int position;

  @Column(name = "tie_unresolved", nullable = false)
  private boolean tieUnresolved;

  /** Racha de los últimos 5 partidos ({@code W} y {@code L}, el primero el más reciente): H52. */
  @Column(length = 5)
  private String form;

  protected Standing() {}

  Standing(Competition competition, Team team, StandingCalculator.Row row) {
    this.competition = competition;
    this.team = team;
    this.points = row.points();
    this.played = row.played();
    this.won = row.won();
    this.lost = row.lost();
    this.setsWon = row.setsWon();
    this.setsLost = row.setsLost();
    this.gamePointsWon = row.gamePointsWon();
    this.gamePointsLost = row.gamePointsLost();
    this.penaltyPoints = row.penaltyPoints();
    this.position = row.position();
    this.tieUnresolved = row.tieUnresolved();
    this.form = row.form();
  }

  public Long getId() {
    return id;
  }

  public Competition getCompetition() {
    return competition;
  }

  public Team getTeam() {
    return team;
  }

  public int getPoints() {
    return points;
  }

  public int getPlayed() {
    return played;
  }

  public int getWon() {
    return won;
  }

  public int getLost() {
    return lost;
  }

  public int getSetsWon() {
    return setsWon;
  }

  public int getSetsLost() {
    return setsLost;
  }

  public int getPenaltyPoints() {
    return penaltyPoints;
  }

  public int getGamePointsWon() {
    return gamePointsWon;
  }

  public int getGamePointsLost() {
    return gamePointsLost;
  }

  public int getPosition() {
    return position;
  }

  public boolean isTieUnresolved() {
    return tieUnresolved;
  }

  public String getForm() {
    return form;
  }
}
