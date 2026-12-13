package com.loschicharros.api.standings.dto;

import com.loschicharros.api.standings.Standing;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.util.List;

/**
 * Fila de la clasificación con su puesto (contrato OpenAPI, {@code StandingResponse}). La racha
 * ({@code form}: {@code W} y {@code L}, el primero el más reciente) llega vacía hasta H52.
 */
public record StandingResponse(
    int position,
    TeamSummary team,
    int points,
    int played,
    int won,
    int lost,
    int setsWon,
    int setsLost,
    int penaltyPoints,
    int gamePointsWon,
    int gamePointsLost,
    boolean tieUnresolved,
    List<String> form) {

  public static StandingResponse from(Standing standing) {
    var form = standing.getForm();
    return new StandingResponse(
        standing.getPosition(),
        TeamSummary.from(standing.getTeam()),
        standing.getPoints(),
        standing.getPlayed(),
        standing.getWon(),
        standing.getLost(),
        standing.getSetsWon(),
        standing.getSetsLost(),
        standing.getPenaltyPoints(),
        standing.getGamePointsWon(),
        standing.getGamePointsLost(),
        standing.isTieUnresolved(),
        form == null ? List.of() : form.chars().mapToObj(Character::toString).toList());
  }
}
