package com.loschicharros.api.trainings;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

/**
 * Fechas de una franja del horario (H47) y RNF-52: la misma hora del reloj con el cambio de hora.
 */
class TrainingCalendarTest {

  private static final LocalTime SIX_PM = LocalTime.of(18, 0);

  @Test
  void shouldKeepTheClockTimeWhenTheHourChanges() {
    // Canarias pasa a la hora de verano el domingo 28/03/2027
    var starts =
        TrainingCalendar.startsBetween(
            DayOfWeek.MONDAY,
            SIX_PM,
            Instant.parse("2027-03-15T00:00:00Z"),
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2027, 4, 5));

    assertThat(starts)
        .containsExactly(
            Instant.parse("2027-03-15T18:00:00Z"),
            Instant.parse("2027-03-22T18:00:00Z"),
            Instant.parse("2027-03-29T17:00:00Z"),
            Instant.parse("2027-04-05T17:00:00Z"));
  }

  @Test
  void shouldSkipTodayIfItHasAlreadyStarted() {
    var starts =
        TrainingCalendar.startsBetween(
            DayOfWeek.MONDAY,
            SIX_PM,
            Instant.parse("2027-03-15T18:30:00Z"),
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2027, 3, 22));

    assertThat(starts).containsExactly(Instant.parse("2027-03-22T18:00:00Z"));
  }

  @Test
  void shouldStartWithTheSeasonAndEndWithIt() {
    var beforeTheSeason =
        TrainingCalendar.startsBetween(
            DayOfWeek.WEDNESDAY,
            SIX_PM,
            Instant.parse("2026-07-01T00:00:00Z"),
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2026, 9, 10));
    var afterTheSeason =
        TrainingCalendar.startsBetween(
            DayOfWeek.WEDNESDAY,
            SIX_PM,
            Instant.parse("2027-07-01T00:00:00Z"),
            LocalDate.of(2026, 9, 1),
            LocalDate.of(2027, 6, 30));

    assertThat(beforeTheSeason)
        .containsExactly(
            Instant.parse("2026-09-02T17:00:00Z"), Instant.parse("2026-09-09T17:00:00Z"));
    assertThat(afterTheSeason).isEmpty();
  }
}
