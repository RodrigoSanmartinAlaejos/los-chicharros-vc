package com.loschicharros.api.matches;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.competitions.Matchday;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.venues.Venue;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Partido de una jornada entre dos equipos de la categoría y la temporada de la competición. El
 * pabellón solo se indica si es uno de los del club.
 */
@Entity
@Table(name = "matches")
public class Match extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "matchday_id")
  private Matchday matchday;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "home_team_id")
  private Team homeTeam;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "away_team_id")
  private Team awayTeam;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "venue_id")
  private Venue venue;

  @Column(name = "starts_at", nullable = false)
  private Instant startsAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private MatchStatus status = MatchStatus.SCHEDULED;

  /** Sets de cada equipo, de 0 a 3: las columnas son TINYINT UNSIGNED. */
  @JdbcTypeCode(SqlTypes.TINYINT)
  @Column(name = "home_sets")
  private Integer homeSets;

  @JdbcTypeCode(SqlTypes.TINYINT)
  @Column(name = "away_sets")
  private Integer awaySets;

  /** Sets y puntos de cada set que gana el equipo que se presentó (H41). */
  private static final int FORFEIT_SETS = 3;

  private static final int FORFEIT_SET_POINTS = 25;

  /** Equipo que no se presentó, solo si el estado es {@code FORFEITED} (H41). */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "forfeited_team_id")
  private Team forfeitedTeam;

  /** Puntos de cada set (H38); vacía en los partidos sin puntos por set. */
  @ElementCollection
  @CollectionTable(name = "match_sets", joinColumns = @JoinColumn(name = "match_id"))
  @OrderBy("number")
  @BatchSize(size = 100)
  private List<MatchSet> sets = new ArrayList<>();

  protected Match() {}

  public Match(Matchday matchday, Team homeTeam, Team awayTeam, Venue venue, Instant startsAt) {
    update(matchday, homeTeam, awayTeam, venue, startsAt);
  }

  /** Cambia la jornada, los equipos, el pabellón y la hora; el estado y el marcador se quedan. */
  public void update(
      Matchday matchday, Team homeTeam, Team awayTeam, Venue venue, Instant startsAt) {
    this.matchday = matchday;
    this.homeTeam = homeTeam;
    this.awayTeam = awayTeam;
    this.venue = venue;
    this.startsAt = startsAt;
  }

  /**
   * Cambia el estado a uno sin resultado (programado, aplazado o cancelado): el marcador, los sets
   * y el equipo que no se presentó se borran.
   */
  public void changeStatus(MatchStatus status) {
    this.status = status;
    this.homeSets = null;
    this.awaySets = null;
    this.forfeitedTeam = null;
    this.sets.clear();
  }

  /**
   * Registra el resultado: el partido queda finalizado con ese marcador y esos sets (vacía si no
   * tiene puntos por set).
   */
  public void finish(int homeSets, int awaySets, List<MatchSet> sets) {
    this.status = MatchStatus.FINISHED;
    this.homeSets = homeSets;
    this.awaySets = awaySets;
    this.forfeitedTeam = null;
    this.sets.clear();
    this.sets.addAll(sets);
  }

  /**
   * Registra una incomparecencia (H41): el partido queda {@code FORFEITED}, 3-0 para el otro equipo
   * y tres sets de 25-0. Sustituye el resultado que hubiera.
   *
   * @param forfeited el local o el visitante: el que no se presentó
   */
  public void forfeit(Team forfeited) {
    var homeForfeited = forfeited.getId().equals(homeTeam.getId());
    this.status = MatchStatus.FORFEITED;
    this.homeSets = homeForfeited ? 0 : FORFEIT_SETS;
    this.awaySets = homeForfeited ? FORFEIT_SETS : 0;
    this.forfeitedTeam = forfeited;
    this.sets.clear();
    for (var number = 1; number <= FORFEIT_SETS; number++) {
      this.sets.add(
          homeForfeited
              ? new MatchSet(number, 0, FORFEIT_SET_POINTS)
              : new MatchSet(number, FORFEIT_SET_POINTS, 0));
    }
  }

  /** Si tiene resultado: finalizado o con incomparecencia. */
  public boolean hasResult() {
    return status == MatchStatus.FINISHED || status == MatchStatus.FORFEITED;
  }

  public void reschedule(Instant startsAt) {
    this.startsAt = startsAt;
  }

  public Long getId() {
    return id;
  }

  public Matchday getMatchday() {
    return matchday;
  }

  public Team getHomeTeam() {
    return homeTeam;
  }

  public Team getAwayTeam() {
    return awayTeam;
  }

  public Venue getVenue() {
    return venue;
  }

  public Instant getStartsAt() {
    return startsAt;
  }

  public MatchStatus getStatus() {
    return status;
  }

  public Integer getHomeSets() {
    return homeSets;
  }

  public Integer getAwaySets() {
    return awaySets;
  }

  public Team getForfeitedTeam() {
    return forfeitedTeam;
  }

  public List<MatchSet> getSets() {
    return List.copyOf(sets);
  }
}
