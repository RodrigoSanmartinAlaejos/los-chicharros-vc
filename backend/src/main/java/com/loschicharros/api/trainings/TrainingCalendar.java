package com.loschicharros.api.trainings;

import com.loschicharros.api.common.time.ClubTime;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Las fechas de una franja del horario (H47): cada semana, el mismo día y la misma hora del reloj
 * de Canarias, aunque cambie la hora (RNF-52). Se guardan en UTC.
 */
final class TrainingCalendar {

  private TrainingCalendar() {}

  /**
   * Inicios de la franja que aún no han empezado, hasta el último día de la temporada.
   *
   * @param day día de la semana
   * @param time hora del reloj en Canarias
   * @param now desde cuándo (lo que ya empezó no se genera)
   * @param seasonStart primer día de la temporada
   * @param seasonEnd último día de la temporada (incluido)
   * @return los inicios en UTC, por orden; vacío si la temporada ya terminó
   */
  static List<Instant> startsBetween(
      DayOfWeek day, LocalTime time, Instant now, LocalDate seasonStart, LocalDate seasonEnd) {
    var today = ClubTime.dayOf(now);
    var from = seasonStart.isAfter(today) ? seasonStart : today;
    var starts = new ArrayList<Instant>();
    for (var date = from.with(TemporalAdjusters.nextOrSame(day));
        !date.isAfter(seasonEnd);
        date = date.plusWeeks(1)) {
      var start = date.atTime(time).atZone(ClubTime.ZONE).toInstant();
      if (start.isAfter(now)) {
        starts.add(start);
      }
    }
    return starts;
  }
}
