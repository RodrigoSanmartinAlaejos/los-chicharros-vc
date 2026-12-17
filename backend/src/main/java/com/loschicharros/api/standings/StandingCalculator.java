package com.loschicharros.api.standings;

import com.loschicharros.api.matches.MatchForm;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cálculo de la clasificación de una competición a partir de sus resultados (H39, RNF-46). No
 * depende de la base de datos: recibe los equipos y los partidos finalizados y devuelve las filas
 * ordenadas, con su puesto. El resultado no depende del orden en que lleguen.
 *
 * <p>Puntos por partido: 3-0 y 3-1 dan 3 al ganador y 0 al perdedor; 3-2, 2 y 1. Orden, según la
 * RFEVB (que aplica la Federación Canaria en lo que no regula): puntos, partidos ganados, cociente
 * de sets y cociente de puntos; si varios equipos siguen empatados, los dos cocientes solo con los
 * partidos entre ellos. Si aún empatan, comparten puesto, se marcan como empate pendiente de
 * resolver por la federación y se ordenan por nombre. Cada fila lleva su racha en la competición
 * ({@link MatchForm}). Los equipos que aún no han jugado no empatan con nadie: van detrás, por
 * nombre, cada uno con su puesto.
 *
 * <p>Una incomparecencia (H41) cuenta como un 3-0: 3 puntos al que se presentó y, al que no, la
 * sanción de la competición, que se le resta (sus puntos pueden quedar en negativo).
 */
final class StandingCalculator {

  private StandingCalculator() {}

  /** Un equipo que juega la competición. */
  record Team(long id, String name) {}

  /**
   * Un partido finalizado. Los puntos de juego cuentan solo si el partido los tiene ({@code
   * withGamePoints}): los que tienen los puntos de cada set (H38). El id y la hora ordenan la racha
   * (H52). {@code forfeitedTeamId}: el equipo que no se presentó, o {@code null} (H41).
   */
  record Result(
      long matchId,
      Instant startsAt,
      long homeTeamId,
      long awayTeamId,
      int homeSets,
      int awaySets,
      boolean withGamePoints,
      int homeGamePoints,
      int awayGamePoints,
      Long forfeitedTeamId) {

    /** Partido sin incomparecencia. */
    Result(
        long matchId,
        Instant startsAt,
        long homeTeamId,
        long awayTeamId,
        int homeSets,
        int awaySets,
        boolean withGamePoints,
        int homeGamePoints,
        int awayGamePoints) {
      this(
          matchId,
          startsAt,
          homeTeamId,
          awayTeamId,
          homeSets,
          awaySets,
          withGamePoints,
          homeGamePoints,
          awayGamePoints,
          null);
    }

    /** Partido sin puntos de juego: solo el marcador en sets. */
    static Result sets(
        long matchId,
        Instant startsAt,
        long homeTeamId,
        long awayTeamId,
        int homeSets,
        int awaySets) {
      return new Result(matchId, startsAt, homeTeamId, awayTeamId, homeSets, awaySets, false, 0, 0);
    }
  }

  /** Fila calculada de la clasificación. */
  record Row(
      Team team,
      int points,
      int played,
      int won,
      int lost,
      int setsWon,
      int setsLost,
      int gamePointsWon,
      int gamePointsLost,
      int penaltyPoints,
      int position,
      boolean tieUnresolved,
      String form) {}

  /** Clasificación sin sanción por incomparecencia. */
  static List<Row> calculate(List<Team> teams, List<Result> results) {
    return calculate(teams, results, 0);
  }

  /**
   * Clasificación de los equipos con los resultados. Un equipo sin partidos sale con ceros.
   *
   * @param forfeitPenalty puntos que se restan por cada incomparecencia (los de la competición)
   * @throws IllegalArgumentException si un resultado es de un equipo que no está en {@code teams} o
   *     no tiene un ganador a 3 sets
   */
  static List<Row> calculate(List<Team> teams, List<Result> results, int forfeitPenalty) {
    var totals = new LinkedHashMap<Long, Totals>();
    teams.stream()
        .sorted(Comparator.comparing(Team::name).thenComparingLong(Team::id))
        .forEach(team -> totals.put(team.id(), new Totals(team)));
    for (var result : results) {
      check(result, totals);
      totals.get(result.homeTeamId()).add(result, true, forfeitPenalty);
      totals.get(result.awayTeamId()).add(result, false, forfeitPenalty);
    }

    var ordered = new ArrayList<Totals>(totals.values());
    ordered.sort(OVERALL);

    var rows = new ArrayList<Row>();
    var from = 0;
    while (from < ordered.size()) {
      var to = from + 1;
      while (to < ordered.size() && OVERALL.compare(ordered.get(from), ordered.get(to)) == 0) {
        to++;
      }
      rows.addAll(resolve(ordered.subList(from, to), results, from + 1));
      from = to;
    }
    return rows;
  }

  /** Puntos, ganados, cociente de sets y cociente de puntos, de mayor a menor. */
  private static final Comparator<Totals> OVERALL =
      Comparator.<Totals>comparingInt(totals -> totals.points)
          .thenComparingInt(totals -> totals.won)
          .thenComparing(totals -> Ratio.of(totals.setsWon, totals.setsLost))
          .thenComparing(totals -> Ratio.of(totals.gamePointsWon, totals.gamePointsLost))
          .reversed();

  /**
   * Ordena un grupo empatado en los cuatro criterios con los partidos entre ellos. {@code first} es
   * el puesto del primero del grupo.
   */
  private static List<Row> resolve(List<Totals> group, List<Result> results, int first) {
    if (group.size() == 1) {
      return List.of(group.getFirst().row(first, false));
    }
    var ids = new HashSet<Long>();
    group.forEach(totals -> ids.add(totals.team.id()));
    var direct = headToHead(ids, results);
    Comparator<Totals> byDirect =
        Comparator.<Totals, Ratio>comparing(totals -> direct.get(totals.team.id()).sets())
            .thenComparing(totals -> direct.get(totals.team.id()).gamePoints())
            .reversed();
    // Los que aún no han jugado van detrás de los que sí y nunca se marcan como empate: al empezar
    // la temporada todos están a cero, y eso no es un empate que tenga que resolver la federación
    var ordered =
        group.stream()
            .sorted(
                byDirect
                    .thenComparing(totals -> totals.played == 0)
                    .thenComparing(totals -> totals.team.name()))
            .toList();

    var rows = new ArrayList<Row>();
    for (var i = 0; i < ordered.size(); i++) {
      var totals = ordered.get(i);
      var tiedBefore = i > 0 && tied(byDirect, ordered.get(i - 1), totals);
      var tiedAfter = i < ordered.size() - 1 && tied(byDirect, totals, ordered.get(i + 1));
      var position = first + i;
      if (tiedBefore) {
        position = rows.getLast().position();
      }
      rows.add(totals.row(position, tiedBefore || tiedAfter));
    }
    return rows;
  }

  private static boolean tied(Comparator<Totals> byDirect, Totals first, Totals second) {
    return first.played > 0 && second.played > 0 && byDirect.compare(first, second) == 0;
  }

  private record Direct(Ratio sets, Ratio gamePoints) {}

  /** Cocientes de sets y de puntos de cada equipo, solo con los partidos entre {@code ids}. */
  private static Map<Long, Direct> headToHead(Set<Long> ids, List<Result> results) {
    var counts = new HashMap<Long, int[]>();
    ids.forEach(id -> counts.put(id, new int[4]));
    for (var result : results) {
      if (!ids.contains(result.homeTeamId()) || !ids.contains(result.awayTeamId())) {
        continue;
      }
      var home = counts.get(result.homeTeamId());
      var away = counts.get(result.awayTeamId());
      home[0] += result.homeSets();
      home[1] += result.awaySets();
      away[0] += result.awaySets();
      away[1] += result.homeSets();
      if (result.withGamePoints()) {
        home[2] += result.homeGamePoints();
        home[3] += result.awayGamePoints();
        away[2] += result.awayGamePoints();
        away[3] += result.homeGamePoints();
      }
    }
    var direct = new HashMap<Long, Direct>();
    counts.forEach(
        (id, c) -> direct.put(id, new Direct(Ratio.of(c[0], c[1]), Ratio.of(c[2], c[3]))));
    return direct;
  }

  private static void check(Result result, Map<Long, Totals> totals) {
    if (!totals.containsKey(result.homeTeamId()) || !totals.containsKey(result.awayTeamId())) {
      throw new IllegalArgumentException("El resultado es de un equipo que no está en la tabla");
    }
    var home = result.homeSets();
    var away = result.awaySets();
    if (!(home == 3 && away >= 0 && away < 3) && !(away == 3 && home >= 0 && home < 3)) {
      throw new IllegalArgumentException("Resultado sin ganador a 3 sets: " + home + "-" + away);
    }
  }

  /**
   * Cociente {@code favor / contra} comparable sin decimales. Sin nada en contra cuenta como
   * infinito si hay algo a favor y como 0 si no (0/0: aún no hay datos).
   */
  private record Ratio(long favor, long against) implements Comparable<Ratio> {

    static Ratio of(long favor, long against) {
      return new Ratio(favor, against);
    }

    private boolean infinite() {
      return against == 0 && favor > 0;
    }

    @Override
    public int compareTo(Ratio other) {
      if (infinite() || other.infinite()) {
        return Boolean.compare(infinite(), other.infinite());
      }
      var left = against == 0 ? 0 : favor * other.denominator();
      var right = other.against == 0 ? 0 : other.favor * denominator();
      return Long.compare(left, right);
    }

    private long denominator() {
      return against == 0 ? 1 : against;
    }
  }

  /** Lo que suma un equipo con sus resultados. */
  private static final class Totals {
    private final Team team;
    private int points;
    private int played;
    private int won;
    private int lost;
    private int setsWon;
    private int setsLost;
    private int gamePointsWon;
    private int gamePointsLost;
    private int penaltyPoints;
    private final List<MatchForm.Played> results = new ArrayList<>();

    Totals(Team team) {
      this.team = team;
    }

    void add(Result result, boolean home, int forfeitPenalty) {
      var favor = home ? result.homeSets() : result.awaySets();
      var against = home ? result.awaySets() : result.homeSets();
      played++;
      results.add(new MatchForm.Played(result.matchId(), result.startsAt(), favor == 3));
      setsWon += favor;
      setsLost += against;
      if (favor == 3) {
        won++;
        points += against == 2 ? 2 : 3;
      } else {
        lost++;
        points += favor == 2 ? 1 : 0;
      }
      if (Long.valueOf(team.id()).equals(result.forfeitedTeamId())) {
        penaltyPoints += forfeitPenalty;
        points -= forfeitPenalty;
      }
      if (result.withGamePoints()) {
        gamePointsWon += home ? result.homeGamePoints() : result.awayGamePoints();
        gamePointsLost += home ? result.awayGamePoints() : result.homeGamePoints();
      }
    }

    Row row(int position, boolean tieUnresolved) {
      return new Row(
          team,
          points,
          played,
          won,
          lost,
          setsWon,
          setsLost,
          gamePointsWon,
          gamePointsLost,
          penaltyPoints,
          position,
          tieUnresolved,
          MatchForm.of(results));
    }
  }
}
