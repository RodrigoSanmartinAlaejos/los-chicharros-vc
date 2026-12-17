package com.loschicharros.api.matches;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.matches.dto.SetScore;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Reglas del set y del partido (H38, RNF-48). */
class SetRulesTest {

  @ParameterizedTest(name = "set {0}: {1}-{2}")
  @CsvSource({
    "1, 25, 23",
    "1, 23, 25",
    "2, 25, 0",
    "3, 26, 24",
    "4, 31, 33",
    "5, 15, 13",
    "5, 16, 14",
    "5, 25, 23",
    "5, 0, 15"
  })
  void shouldAcceptValidSets(int number, int home, int away) {
    assertThat(SetRules.setError(number, home, away)).isNull();
  }

  @ParameterizedTest(name = "set {0}: {1}-{2} → {3}")
  @CsvSource(
      delimiter = '|',
      value = {
        "1 | 25 | 24 | Un set se gana con 2 puntos de ventaja.",
        "1 | 20 | 20 | Un set se gana con 2 puntos de ventaja.",
        "2 | 24 | 20 | Un set se gana al llegar a 25.",
        "3 | 26 | 20 | Pasado de 25, el set acaba con 2 puntos de diferencia.",
        "5 | 25 | 20 | El quinto set se juega a 15: pasado de 15, acaba con 2 puntos de diferencia.",
        "5 | 14 | 10 | El quinto set se gana al llegar a 15."
      })
  void shouldExplainWhatIsWrongWithASet(int number, int home, int away, String message) {
    assertThat(SetRules.setError(number, home, away)).isEqualTo(message);
  }

  @Test
  void shouldCalculateTheScoreFromTheSets() {
    assertThat(SetRules.check(sets("25-20", "23-25", "25-18", "25-22")))
        .isEqualTo(new SetRules.Score(3, 1));
    assertThat(SetRules.check(sets("20-25", "20-25", "20-25"))).isEqualTo(new SetRules.Score(0, 3));
    assertThat(SetRules.check(sets("25-20", "20-25", "25-20", "20-25", "15-13")))
        .isEqualTo(new SetRules.Score(3, 2));
  }

  @Test
  void shouldRejectTheWrongSetWithItsIndex() {
    assertError(sets("25-20", "23-25", "25-24"), "sets[2]", "Un set se gana con 2 puntos");
  }

  @Test
  void shouldRejectASetAfterTheMatchWasDecided() {
    assertError(
        sets("25-20", "25-20", "25-20", "25-20"), "sets[3]", "El partido ya estaba decidido");
  }

  @Test
  void shouldRejectMissingSetsAndGaps() {
    assertError(List.of(), "sets", "Faltan los puntos de cada set");
    assertError(null, "sets", "Faltan los puntos de cada set");
    assertError(sets("25-20", "25-20"), "sets", "Faltan sets: gana el partido quien llega a 3");
    assertError(
        List.of(new SetScore(1, 25, 20), new SetScore(3, 25, 20), new SetScore(4, 25, 20)),
        "sets[1].number",
        "Los sets van seguidos");
  }

  @Test
  void shouldCheckTheScoreOfAMatchWithoutSets() {
    assertThat(SetRules.checkScore(3, 1)).isEqualTo(new SetRules.Score(3, 1));
    assertThat(SetRules.checkScore(2, 3)).isEqualTo(new SetRules.Score(2, 3));
    for (var score : new int[][] {{3, 3}, {2, 1}, {0, 0}}) {
      assertThatThrownBy(() -> SetRules.checkScore(score[0], score[1]))
          .isInstanceOf(InvalidFieldException.class)
          .hasMessageStartingWith("Uno de los dos tiene que llegar a 3 sets");
    }
    assertThatThrownBy(() -> SetRules.checkScore(3, null))
        .extracting(error -> ((InvalidFieldException) error).getField())
        .isEqualTo("awaySets");
  }

  private static void assertError(List<SetScore> sets, String field, String message) {
    assertThatThrownBy(() -> SetRules.check(sets))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageStartingWith(message)
        .extracting(error -> ((InvalidFieldException) error).getField())
        .isEqualTo(field);
  }

  private static List<SetScore> sets(String... points) {
    var sets = new ArrayList<SetScore>();
    for (int i = 0; i < points.length; i++) {
      var parts = points[i].split("-");
      sets.add(new SetScore(i + 1, Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
    }
    return sets;
  }
}
