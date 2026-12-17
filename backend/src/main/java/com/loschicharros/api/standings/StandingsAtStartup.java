package com.loschicharros.api.standings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Recalcula la clasificación de todas las competiciones al arrancar la API (H39, decidido el
 * 2026-12-12). Es idempotente: en {@code dev} y {@code staging} rellena las tablas con los partidos
 * de la semilla, y en {@code prod} sustituye en el primer arranque las que se escribieron a mano en
 * la fase 1. Cada competición va en su propia transacción: si una falla, las demás se guardan.
 */
@Component
class StandingsAtStartup {

  private static final Logger log = LoggerFactory.getLogger(StandingsAtStartup.class);

  private final StandingService standings;

  StandingsAtStartup(StandingService standings) {
    this.standings = standings;
  }

  @EventListener(ApplicationReadyEvent.class)
  void recalculateAll() {
    var ids = standings.competitionIds();
    var failed = 0;
    for (var id : ids) {
      try {
        standings.recalculate(id);
      } catch (RuntimeException e) {
        failed++;
        log.error("No se ha podido recalcular la clasificación de la competición {}", id, e);
      }
    }
    log.info(
        "Clasificaciones recalculadas al arrancar: {} de {} competiciones",
        ids.size() - failed,
        ids.size());
  }
}
