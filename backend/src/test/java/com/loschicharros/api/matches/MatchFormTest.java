package com.loschicharros.api.matches;

import static org.assertj.core.api.Assertions.assertThat;

import com.loschicharros.api.matches.MatchForm.Played;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Racha de un equipo (H52): la misma regla para la clasificación y para su página. */
class MatchFormTest {

  private static final Instant SATURDAY = Instant.parse("2026-11-14T10:00:00Z");

  @Test
  void shouldKeepTheLastFiveMostRecentFirstWhateverTheOrder() {
    // Dado: siete partidos en cualquier orden, uno por día
    var played =
        List.of(
            played(3, 3, true),
            played(1, 1, false),
            played(7, 7, false),
            played(5, 5, true),
            played(2, 2, true),
            played(6, 6, true),
            played(4, 4, false));

    // Entonces: del 7 al 3
    assertThat(MatchForm.of(played)).isEqualTo("LWWLW");
  }

  @Test
  void shouldPutTheHigherIdFirstWhenTwoMatchesStartAtTheSameTime() {
    assertThat(MatchForm.of(List.of(played(8, 0, false), played(9, 0, true)))).isEqualTo("WL");
  }

  @Test
  void shouldBeNullWithoutMatchesAndGiveTheLettersBack() {
    assertThat(MatchForm.of(List.of())).isNull();
    assertThat(MatchForm.letters(null)).isEmpty();
    assertThat(MatchForm.letters("WLW")).containsExactly("W", "L", "W");
  }

  private static Played played(long id, int days, boolean won) {
    return new Played(id, SATURDAY.plusSeconds(86_400L * days), won);
  }
}
