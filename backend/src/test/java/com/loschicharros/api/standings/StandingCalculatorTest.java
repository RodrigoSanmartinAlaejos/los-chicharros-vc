package com.loschicharros.api.standings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.loschicharros.api.standings.StandingCalculator.Result;
import com.loschicharros.api.standings.StandingCalculator.Row;
import com.loschicharros.api.standings.StandingCalculator.Team;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** Cálculo de la clasificación con cada caso del plan (H39, RNF-46). */
class StandingCalculatorTest {

  private static final Team ANAGA = new Team(1, "Anaga Vóley");
  private static final Team BARLOVENTO = new Team(2, "Vóley Barlovento");
  private static final Team CHICHARROS = new Team(3, "Los Chicharros V.C.");
  private static final Team ROQUE = new Team(4, "Roque Vóley");
  private static final Team TABAIBA = new Team(5, "Club Voleibol Tabaiba");
  private static final List<Team> ALL = List.of(ANAGA, BARLOVENTO, CHICHARROS, ROQUE, TABAIBA);
  private static final AtomicLong NEXT_ID = new AtomicLong();

  @Test
  void shouldGiveThreePointsToWinnerAndNoneToLoserWhen3to0Or3to1() {
    // Cuando
    var rows =
        StandingCalculator.calculate(
            List.of(ANAGA, ROQUE, TABAIBA),
            List.of(win(ANAGA, ROQUE, 3, 0), win(TABAIBA, ANAGA, 1, 3)));

    // Entonces
    assertThat(row(rows, ANAGA))
        .extracting(Row::points, Row::played, Row::won, Row::lost, Row::setsWon, Row::setsLost)
        .containsExactly(6, 2, 2, 0, 6, 1);
    assertThat(row(rows, ROQUE).points()).isZero();
    assertThat(row(rows, TABAIBA).points()).isZero();
  }

  @Test
  void shouldGiveTwoPointsToWinnerAndOneToLoserWhen3to2() {
    var rows =
        StandingCalculator.calculate(List.of(ANAGA, ROQUE), List.of(win(ROQUE, ANAGA, 2, 3)));

    assertThat(row(rows, ANAGA).points()).isEqualTo(2);
    assertThat(row(rows, ROQUE))
        .extracting(Row::points, Row::won, Row::lost, Row::setsWon, Row::setsLost)
        .containsExactly(1, 0, 1, 2, 3);
  }

  @Test
  void shouldListTeamsWithoutResultsWithZerosAfterTheRest() {
    var rows = StandingCalculator.calculate(ALL, List.of(win(ROQUE, ANAGA, 3, 1)));

    assertThat(rows).hasSize(5);
    assertThat(rows.getFirst().team()).isEqualTo(ROQUE);
    assertThat(row(rows, CHICHARROS))
        .extracting(Row::points, Row::played, Row::setsWon, Row::setsLost)
        .containsExactly(0, 0, 0, 0);
  }

  @Test
  void shouldBreakTieOnPointsByMatchesWon() {
    // Dado: Anaga y Barlovento suman 4 puntos; Anaga con dos victorias 3-2 y Barlovento con una
    // victoria 3-0 y una derrota 2-3
    var results =
        List.of(
            win(ANAGA, ROQUE, 3, 2),
            win(ANAGA, TABAIBA, 3, 2),
            win(BARLOVENTO, ROQUE, 3, 0),
            win(BARLOVENTO, TABAIBA, 2, 3));

    // Cuando
    var rows = StandingCalculator.calculate(ALL, results);

    // Entonces
    assertThat(row(rows, ANAGA).points()).isEqualTo(row(rows, BARLOVENTO).points()).isEqualTo(4);
    assertThat(names(rows)).containsSubsequence(ANAGA.name(), BARLOVENTO.name());
    assertThat(row(rows, ANAGA).position()).isLessThan(row(rows, BARLOVENTO).position());
  }

  @Test
  void shouldBreakTieOnPointsAndWinsBySetRatio() {
    // Dado: los dos con 3 puntos y una victoria; Anaga, 3 sets a favor y 3 en contra (1,0);
    // Barlovento, 3 a favor y 4 en contra (0,75)
    var results =
        List.of(
            win(ANAGA, ROQUE, 3, 0),
            win(ANAGA, TABAIBA, 0, 3),
            win(BARLOVENTO, ROQUE, 3, 1),
            win(BARLOVENTO, TABAIBA, 0, 3));

    var rows = StandingCalculator.calculate(ALL, results);

    assertThat(row(rows, ANAGA).position()).isLessThan(row(rows, BARLOVENTO).position());
    assertThat(rows).noneMatch(Row::tieUnresolved);
  }

  @Test
  void shouldBreakTieOnSetsByGamePointRatioWhenMatchesHaveThem() {
    // Dado: el mismo marcador para los dos, pero Barlovento ganó sus sets por más puntos
    var results =
        List.of(
            withPoints(ANAGA, ROQUE, 3, 0, 75, 60), withPoints(BARLOVENTO, TABAIBA, 3, 0, 75, 40));

    var rows = StandingCalculator.calculate(ALL, results);

    assertThat(names(rows).subList(0, 2)).containsExactly(BARLOVENTO.name(), ANAGA.name());
    assertThat(row(rows, BARLOVENTO))
        .extracting(Row::gamePointsWon, Row::gamePointsLost)
        .containsExactly(75, 40);
    assertThat(row(rows, ANAGA).position()).isEqualTo(2);
  }

  @Test
  void shouldIgnoreGamePointsOfMatchesWithoutThem() {
    var rows =
        StandingCalculator.calculate(List.of(ANAGA, ROQUE), List.of(win(ANAGA, ROQUE, 3, 0)));

    assertThat(row(rows, ANAGA))
        .extracting(Row::gamePointsWon, Row::gamePointsLost)
        .containsExactly(0, 0);
  }

  @Test
  void shouldBreakTieInEverythingByHeadToHeadMatches() {
    // Dado: Chicharros y Barlovento, 3 puntos, una victoria y 4-4 en sets; Chicharros ganó a
    // Barlovento 3-1
    var results =
        List.of(
            win(CHICHARROS, BARLOVENTO, 3, 1),
            win(ROQUE, CHICHARROS, 3, 1),
            win(BARLOVENTO, TABAIBA, 3, 1));

    var rows =
        StandingCalculator.calculate(List.of(BARLOVENTO, CHICHARROS, ROQUE, TABAIBA), results);

    // Entonces: Roque primero; después, Chicharros por el enfrentamiento directo
    assertThat(names(rows))
        .containsExactly(ROQUE.name(), CHICHARROS.name(), BARLOVENTO.name(), TABAIBA.name());
    assertThat(rows).extracting(Row::position).containsExactly(1, 2, 3, 4);
    assertThat(rows).noneMatch(Row::tieUnresolved);
  }

  @Test
  void shouldShareTheSamePositionWhenTiedInEverythingAndSkipTheNext() {
    // Dado: un círculo, cada uno gana 3-1 a otro: empatan en todo, también entre ellos. Anaga no
    // ha jugado y Tabaiba perdió
    var results =
        List.of(
            win(CHICHARROS, BARLOVENTO, 3, 1),
            win(BARLOVENTO, ROQUE, 3, 1),
            win(ROQUE, CHICHARROS, 3, 1),
            win(TABAIBA, ANAGA, 0, 3));

    var rows = StandingCalculator.calculate(ALL, results);

    // Entonces: Anaga primero; los tres empatados comparten el 2.º, por nombre; Tabaiba, 5.º
    assertThat(names(rows))
        .containsExactly(
            ANAGA.name(), CHICHARROS.name(), ROQUE.name(), BARLOVENTO.name(), TABAIBA.name());
    assertThat(rows).extracting(Row::position).containsExactly(1, 2, 2, 2, 5);
    assertThat(rows).extracting(Row::tieUnresolved).containsExactly(false, true, true, true, false);
  }

  @Test
  void shouldGiveEachTeamItsLastFiveResultsMostRecentFirst() {
    // Dado: Anaga juega seis partidos, uno por semana: gana, pierde, gana, gana, gana y pierde
    var results =
        List.of(
            win(ANAGA, ROQUE, 3, 0),
            win(ANAGA, TABAIBA, 2, 3),
            win(BARLOVENTO, ANAGA, 1, 3),
            win(ANAGA, CHICHARROS, 3, 2),
            win(ROQUE, ANAGA, 0, 3),
            win(TABAIBA, ANAGA, 3, 1));

    var rows = StandingCalculator.calculate(ALL, results);

    // Entonces: los cinco últimos, el más reciente primero; el primer partido ya no cuenta
    assertThat(row(rows, ANAGA).form()).isEqualTo("LWWWL");
    assertThat(row(rows, TABAIBA).form()).isEqualTo("WW");
    assertThat(row(rows, BARLOVENTO).form()).isEqualTo("L");
  }

  @Test
  void shouldLeaveTheFormEmptyWhenTheTeamHasNotPlayed() {
    var rows = StandingCalculator.calculate(ALL, List.of(win(ANAGA, ROQUE, 3, 0)));

    assertThat(row(rows, CHICHARROS).form()).isNull();
  }

  @Test
  void shouldNotMarkTeamsWithoutMatchesAsTiedAtTheStartOfTheSeason() {
    // Dado: nadie ha jugado todavía
    var rows = StandingCalculator.calculate(ALL, List.of());

    // Entonces: por nombre, cada uno con su puesto y sin empate que resolver
    assertThat(names(rows))
        .containsExactly(
            ANAGA.name(), TABAIBA.name(), CHICHARROS.name(), ROQUE.name(), BARLOVENTO.name());
    assertThat(rows).extracting(Row::position).containsExactly(1, 2, 3, 4, 5);
    assertThat(rows).noneMatch(Row::tieUnresolved);
  }

  @Test
  void shouldNotDependOnTheOrderOfTeamsAndResults() {
    var results =
        new ArrayList<>(
            List.of(
                win(CHICHARROS, BARLOVENTO, 3, 1),
                win(BARLOVENTO, ROQUE, 3, 1),
                win(ROQUE, CHICHARROS, 3, 1),
                win(TABAIBA, ANAGA, 2, 3),
                withPoints(ANAGA, ROQUE, 3, 2, 110, 104)));
    var teams = new ArrayList<>(ALL);
    var expected = StandingCalculator.calculate(teams, results);

    var random = new Random(282);
    for (var i = 0; i < 20; i++) {
      Collections.shuffle(results, random);
      Collections.shuffle(teams, random);
      assertThat(StandingCalculator.calculate(teams, results)).isEqualTo(expected);
    }
  }

  @Test
  void shouldRejectResultsWithoutWinnerOrOfUnknownTeams() {
    assertThatThrownBy(() -> StandingCalculator.calculate(ALL, List.of(win(ANAGA, ROQUE, 2, 2))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> StandingCalculator.calculate(List.of(ANAGA), List.of(win(ANAGA, ROQUE, 3, 0))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldGiveThreePointsToTheTeamThatShowedUpAndSubtractThePenaltyFromTheOther() {
    // Una incomparecencia de Roque con sanción de 1 y otra con sanción de 2 (H41)
    for (var penalty : new int[] {1, 2}) {
      var rows =
          StandingCalculator.calculate(
              List.of(ANAGA, ROQUE), List.of(forfeit(ANAGA, ROQUE, ROQUE)), penalty);

      assertThat(row(rows, ANAGA))
          .extracting(Row::points, Row::won, Row::setsWon, Row::gamePointsWon, Row::penaltyPoints)
          .containsExactly(3, 1, 3, 75, 0);
      assertThat(row(rows, ROQUE))
          .extracting(Row::points, Row::played, Row::lost, Row::gamePointsLost, Row::penaltyPoints)
          .containsExactly(-penalty, 1, 1, 75, penalty);
      assertThat(row(rows, ROQUE).form()).isEqualTo("L");
    }
  }

  @Test
  void shouldAddThePenaltyOfEachForfeitOfTheSameTeam() {
    var rows =
        StandingCalculator.calculate(
            List.of(ANAGA, ROQUE, TABAIBA),
            List.of(
                forfeit(ANAGA, ROQUE, ROQUE),
                forfeit(ROQUE, TABAIBA, ROQUE),
                win(ROQUE, ANAGA, 3, 2)),
            1);

    // 2 puntos del 3-2 menos 2 de sanción
    assertThat(row(rows, ROQUE))
        .extracting(Row::points, Row::penaltyPoints, Row::played)
        .containsExactly(0, 2, 3);
    assertThat(names(rows)).containsExactly("Anaga Vóley", "Club Voleibol Tabaiba", "Roque Vóley");
  }

  /** Incomparecencia: 3-0 y 25-0 en cada set para el que se presentó (H41). */
  private static Result forfeit(Team home, Team away, Team forfeited) {
    var id = NEXT_ID.incrementAndGet();
    var homeWins = forfeited.equals(away);
    return new Result(
        id,
        day(id),
        home.id(),
        away.id(),
        homeWins ? 3 : 0,
        homeWins ? 0 : 3,
        true,
        homeWins ? 75 : 0,
        homeWins ? 0 : 75,
        forfeited.id());
  }

  /** Cada partido nuevo, una semana después del anterior (la racha va por fecha). */
  private static Result win(Team home, Team away, int homeSets, int awaySets) {
    var id = NEXT_ID.incrementAndGet();
    return Result.sets(id, day(id), home.id(), away.id(), homeSets, awaySets);
  }

  private static Result withPoints(
      Team home, Team away, int homeSets, int awaySets, int homePoints, int awayPoints) {
    var id = NEXT_ID.incrementAndGet();
    return new Result(
        id, day(id), home.id(), away.id(), homeSets, awaySets, true, homePoints, awayPoints);
  }

  private static Instant day(long id) {
    return Instant.parse("2026-09-05T09:00:00Z").plus(Duration.ofDays(7 * id));
  }

  private static Row row(List<Row> rows, Team team) {
    return rows.stream().filter(row -> row.team().equals(team)).findFirst().orElseThrow();
  }

  private static List<String> names(List<Row> rows) {
    return rows.stream().map(row -> row.team().name()).toList();
  }
}
