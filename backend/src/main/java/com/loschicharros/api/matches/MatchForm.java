package com.loschicharros.api.matches;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Racha de un equipo (H52): sus últimos 5 partidos jugados, del más reciente al más antiguo, con
 * {@code W} si lo ganó y {@code L} si lo perdió (contrato OpenAPI, {@code Form}). La usan la
 * clasificación (solo los partidos de esa competición) y la página del equipo (todos los suyos),
 * para que las dos cuenten igual.
 */
public final class MatchForm {

  /** Partidos que entran en la racha. */
  public static final int LENGTH = 5;

  private static final Comparator<Played> MOST_RECENT_FIRST =
      Comparator.comparing(Played::startsAt).thenComparingLong(Played::matchId).reversed();

  private MatchForm() {}

  /** Un partido jugado por el equipo: cuándo empezó y si lo ganó. */
  public record Played(long matchId, Instant startsAt, boolean won) {}

  /**
   * La racha como texto ({@code "WWLWL"}), o {@code null} si aún no ha jugado. No depende del orden
   * de la lista: a la misma hora, va primero el partido con el id más alto.
   */
  public static String of(List<Played> played) {
    if (played.isEmpty()) {
      return null;
    }
    return played.stream()
        .sorted(MOST_RECENT_FIRST)
        .limit(LENGTH)
        .map(match -> match.won() ? "W" : "L")
        .collect(Collectors.joining());
  }

  /** La racha guardada, letra a letra; vacía si es {@code null}. */
  public static List<String> letters(String form) {
    return form == null ? List.of() : form.chars().mapToObj(Character::toString).toList();
  }

  /**
   * Los partidos finalizados con marcador del equipo, para su racha.
   *
   * @param teamId el equipo; los partidos en que no juega se ignoran
   */
  public static List<Played> playedBy(long teamId, List<Match> matches) {
    return matches.stream()
        .filter(match -> match.getStatus() == MatchStatus.FINISHED)
        .filter(match -> match.getHomeSets() != null && match.getAwaySets() != null)
        .filter(
            match -> match.getHomeTeam().getId() == teamId || match.getAwayTeam().getId() == teamId)
        .map(match -> {
          var home = match.getHomeTeam().getId() == teamId;
          var sets = home ? match.getHomeSets() : match.getAwaySets();
          return new Played(match.getId(), match.getStartsAt(), sets == 3);
        })
        .toList();
  }
}
