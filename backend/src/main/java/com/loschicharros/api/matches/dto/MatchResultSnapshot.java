package com.loschicharros.api.matches.dto;

import com.loschicharros.api.matches.Match;
import com.loschicharros.api.matches.MatchStatus;
import java.util.List;

/**
 * Estado del resultado de un partido en un momento (contrato OpenAPI, {@code MatchResultSnapshot}):
 * lo que guarda el historial de cambios como valor anterior y nuevo.
 */
public record MatchResultSnapshot(
    MatchStatus status,
    Integer homeSets,
    Integer awaySets,
    List<SetScore> sets,
    Long forfeitedTeamId) {

  public static MatchResultSnapshot of(Match match) {
    return new MatchResultSnapshot(
        match.getStatus(),
        match.getHomeSets(),
        match.getAwaySets(),
        match.getSets().stream().map(SetScore::from).toList(),
        match.getForfeitedTeam() == null ? null : match.getForfeitedTeam().getId());
  }
}
