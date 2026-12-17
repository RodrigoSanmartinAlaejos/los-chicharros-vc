package com.loschicharros.api.matches;

import java.time.Instant;

/**
 * Un partido ha cambiado de hora o de equipos (H44): las convocatorias ajustan su fecha límite y
 * quitan las de un equipo que ya no juega el partido. Se publica dentro de la transacción.
 */
public record MatchChangedEvent(Long matchId, Instant startsAt, Long homeTeamId, Long awayTeamId) {

  static MatchChangedEvent of(Match match) {
    return new MatchChangedEvent(
        match.getId(),
        match.getStartsAt(),
        match.getHomeTeam().getId(),
        match.getAwayTeam().getId());
  }
}
