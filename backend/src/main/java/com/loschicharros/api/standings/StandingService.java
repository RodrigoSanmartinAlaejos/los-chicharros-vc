package com.loschicharros.api.standings;

import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.competitions.Competition;
import com.loschicharros.api.matches.Match;
import com.loschicharros.api.matches.MatchSet;
import com.loschicharros.api.standings.dto.StandingResponse;
import com.loschicharros.api.teams.Team;
import jakarta.persistence.EntityManager;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Clasificación de cada competición (H21, H39). Desde H39 se calcula con los partidos: {@link
 * #recalculate} la regenera entera cada vez que cambia uno de ellos, en la misma transacción
 * (RNF-45), y al arrancar la API ({@link StandingsAtStartup}). Nadie la edita a mano.
 */
@Service
@Transactional(readOnly = true)
public class StandingService {

  /** Por puesto y, a igualdad (empate sin resolver), por nombre del equipo. */
  private static final Comparator<Standing> STORED_ORDER =
      Comparator.comparingInt(Standing::getPosition)
          .thenComparing(standing -> standing.getTeam().getName());

  private final StandingRepository standings;
  private final EntityManager entityManager;

  public StandingService(StandingRepository standings, EntityManager entityManager) {
    this.standings = standings;
    this.entityManager = entityManager;
  }

  /**
   * Clasificación de una competición, ordenada, con el puesto de cada equipo.
   *
   * @throws ResourceNotFoundException si la competición no existe
   */
  public List<StandingResponse> findByCompetition(Long competitionId) {
    competition(competitionId);
    return standings.findByCompetitionId(competitionId).stream()
        .sorted(STORED_ORDER)
        .map(StandingResponse::from)
        .toList();
  }

  /**
   * Regenera la clasificación de una competición con sus partidos: juegan los equipos que tienen
   * algún partido en ella (en cualquier estado) y suman los finalizados con marcador y las
   * incomparecencias, que restan la sanción de la competición (H41). Recalcular dos veces da la
   * misma tabla (RNF-46). Se llama dentro de la transacción que cambia el partido.
   *
   * @throws ResourceNotFoundException si la competición no existe
   */
  @Transactional
  public void recalculate(Long competitionId) {
    var competition = competition(competitionId);
    var matches =
        entityManager
            .createQuery(
                "SELECT m FROM Match m JOIN FETCH m.homeTeam JOIN FETCH m.awayTeam"
                    + " WHERE m.matchday.competition.id = :competitionId",
                Match.class)
            .setParameter("competitionId", competitionId)
            .getResultList();

    var teams = new LinkedHashMap<Long, Team>();
    matches.stream()
        .flatMap(match -> Stream.of(match.getHomeTeam(), match.getAwayTeam()))
        .forEach(team -> teams.putIfAbsent(team.getId(), team));
    var results =
        matches.stream()
            .filter(Match::hasResult)
            .filter(match -> match.getHomeSets() != null && match.getAwaySets() != null)
            .map(StandingService::result)
            .toList();
    var rows =
        StandingCalculator.calculate(
            teams.values().stream()
                .map(team -> new StandingCalculator.Team(team.getId(), team.getName()))
                .toList(),
            results,
            competition.getForfeitPenaltyPoints());

    standings.deleteByCompetition(competitionId);
    standings.saveAll(
        rows.stream()
            .map(row -> new Standing(competition, teams.get(row.team().id()), row))
            .toList());
  }

  /**
   * Un partido finalizado para el cálculo: con los puntos de juego de sus sets si los tiene (H38);
   * los partidos sin puntos por set solo cuentan con su marcador.
   */
  private static StandingCalculator.Result result(Match match) {
    var sets = match.getSets();
    return new StandingCalculator.Result(
        match.getId(),
        match.getStartsAt(),
        match.getHomeTeam().getId(),
        match.getAwayTeam().getId(),
        match.getHomeSets(),
        match.getAwaySets(),
        !sets.isEmpty(),
        sets.stream().mapToInt(MatchSet::getHomePoints).sum(),
        sets.stream().mapToInt(MatchSet::getAwayPoints).sum(),
        match.getForfeitedTeam() == null ? null : match.getForfeitedTeam().getId());
  }

  /** Ids de todas las competiciones, para recalcularlas al arrancar. */
  public List<Long> competitionIds() {
    return entityManager
        .createQuery("SELECT c.id FROM Competition c ORDER BY c.id", Long.class)
        .getResultList();
  }

  private Competition competition(Long id) {
    var competition = entityManager.find(Competition.class, id);
    if (competition == null) {
      throw new ResourceNotFoundException("competición", id);
    }
    return competition;
  }
}
