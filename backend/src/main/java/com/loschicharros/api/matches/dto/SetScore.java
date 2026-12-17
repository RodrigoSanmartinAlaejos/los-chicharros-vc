package com.loschicharros.api.matches.dto;

import com.loschicharros.api.matches.MatchSet;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Un set (contrato OpenAPI, {@code SetScore}): el ganador llega a 25 (15 en el quinto) con 2 de
 * ventaja, o pasa de esa cifra con exactamente 2 (RNF-48). Lo comprueba {@code SetRules}.
 */
public record SetScore(
    @NotNull @Min(1) @Max(5) Integer number,
    @NotNull @Min(0) @Max(999) Integer homePoints,
    @NotNull @Min(0) @Max(999) Integer awayPoints) {

  public static SetScore from(MatchSet set) {
    return new SetScore(set.getNumber(), set.getHomePoints(), set.getAwayPoints());
  }
}
