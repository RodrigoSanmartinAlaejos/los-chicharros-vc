package com.loschicharros.api.matches;

import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.matches.dto.SetScore;
import java.util.List;

/**
 * Reglas del voleibol para los puntos de cada set (H38, RNF-48) y para el marcador de un partido
 * entre rivales sin sets (H42): los sets 1 a 4 se ganan a 25 y el quinto a 15, con 2 de ventaja;
 * pasada esa cifra, el set acaba con exactamente 2 de diferencia. Los sets van seguidos desde el 1,
 * gana el partido quien llega a 3 y no hay sets después.
 *
 * <p>Clase pura, sin base de datos: la prueban los tests unitarios. Los errores van en {@code
 * sets[n]} (el índice de la lista, desde 0) para que la web los muestre junto a ese set.
 */
public final class SetRules {

  /** Sets que hay que ganar para ganar el partido. */
  public static final int SETS_TO_WIN = 3;

  private SetRules() {}

  /** Marcador en sets que sale de los puntos de cada set. */
  public record Score(int homeSets, int awaySets) {}

  /**
   * Comprueba los sets de un partido y calcula su marcador.
   *
   * @param sets los sets en el orden en que se jugaron
   * @return el marcador: uno de los dos llega a 3 y el otro se queda por debajo
   * @throws InvalidFieldException con el primer error, en {@code sets} o en {@code sets[n]}
   */
  public static Score check(List<SetScore> sets) {
    if (sets == null || sets.isEmpty()) {
      throw new InvalidFieldException("sets", "Faltan los puntos de cada set");
    }
    int home = 0;
    int away = 0;
    for (int i = 0; i < sets.size(); i++) {
      var set = sets.get(i);
      var field = "sets[" + i + "]";
      if (home == SETS_TO_WIN || away == SETS_TO_WIN) {
        throw new InvalidFieldException(field, "El partido ya estaba decidido: sobra este set");
      }
      if (set.number() != i + 1) {
        throw new InvalidFieldException(
            field + ".number", "Los sets van seguidos: este tendría que ser el " + (i + 1));
      }
      var error = setError(set.number(), set.homePoints(), set.awayPoints());
      if (error != null) {
        throw new InvalidFieldException(field, error);
      }
      if (set.homePoints() > set.awayPoints()) {
        home++;
      } else {
        away++;
      }
    }
    if (home < SETS_TO_WIN && away < SETS_TO_WIN) {
      throw new InvalidFieldException(
          "sets", "Faltan sets: gana el partido quien llega a 3 (va " + home + "-" + away + ")");
    }
    return new Score(home, away);
  }

  /**
   * Comprueba el marcador de un partido sin puntos por set (entre rivales, H42): uno de los dos
   * llega a 3 y el otro se queda por debajo.
   *
   * @param homeSets sets del local
   * @param awaySets sets del visitante
   * @return el marcador
   * @throws InvalidFieldException en {@code homeSets} o {@code awaySets}
   */
  public static Score checkScore(Integer homeSets, Integer awaySets) {
    if (homeSets == null || awaySets == null) {
      throw new InvalidFieldException(
          homeSets == null ? "homeSets" : "awaySets",
          "Indica el marcador de los dos equipos o los puntos de cada set");
    }
    var valid =
        (homeSets == SETS_TO_WIN && awaySets < SETS_TO_WIN)
            || (awaySets == SETS_TO_WIN && homeSets < SETS_TO_WIN);
    if (!valid) {
      throw new InvalidFieldException(
          "homeSets", "Uno de los dos tiene que llegar a 3 sets y el otro quedarse en menos de 3");
    }
    return new Score(homeSets, awaySets);
  }

  /**
   * Qué falla en un set, o {@code null} si es válido.
   *
   * @param number número del set, de 1 a 5
   * @param homePoints puntos del local
   * @param awayPoints puntos del visitante
   * @return el mensaje del error, o {@code null}
   */
  public static String setError(int number, int homePoints, int awayPoints) {
    var target = number == 5 ? 15 : 25;
    var winner = Math.max(homePoints, awayPoints);
    var loser = Math.min(homePoints, awayPoints);
    if (winner - loser < 2) {
      return "Un set se gana con 2 puntos de ventaja.";
    }
    if (winner < target) {
      return number == 5
          ? "El quinto set se gana al llegar a 15."
          : "Un set se gana al llegar a 25.";
    }
    if (winner > target && winner - loser != 2) {
      return number == 5
          ? "El quinto set se juega a 15: pasado de 15, acaba con 2 puntos de diferencia."
          : "Pasado de 25, el set acaba con 2 puntos de diferencia.";
    }
    return null;
  }
}
