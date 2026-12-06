package com.loschicharros.api.auth;

import com.loschicharros.api.common.time.ClubTime;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Borra los refresh tokens que ya no sirven: caducados o revocados hace más de {@link #RETENTION}
 * (#218). Hasta entonces se guardan, para detectar la reutilización de un token robado.
 *
 * <p>Se ejecuta cada día a las 04:00 de Canarias y también al arrancar: en Render la API se duerme
 * a los 15 minutos sin peticiones, y a las 04:00 puede no estar despierta. Borra por lotes de
 * {@link #BATCH_SIZE}, cada uno en su transacción, para no hacer una transacción enorme en TiDB.
 * Los tokens de cuenta ({@code account_tokens}) se añadirán aquí en H22 (#186), que crea la tabla.
 */
@Component
class TokenCleanup {

  static final Duration RETENTION = Duration.ofDays(7);
  static final int BATCH_SIZE = 1000;

  private static final Logger log = LoggerFactory.getLogger(TokenCleanup.class);

  private final RefreshTokenRepository tokens;
  private final Clock clock;
  private final int batchSize;

  @Autowired
  TokenCleanup(RefreshTokenRepository tokens) {
    this(tokens, Clock.systemUTC(), BATCH_SIZE);
  }

  TokenCleanup(RefreshTokenRepository tokens, Clock clock, int batchSize) {
    this.tokens = tokens;
    this.clock = clock;
    this.batchSize = batchSize;
  }

  @EventListener(ApplicationReadyEvent.class)
  void atStartup() {
    run();
  }

  @Scheduled(cron = "0 0 4 * * *", zone = ClubTime.ZONE_ID)
  void daily() {
    run();
  }

  /** Borra los tokens que ya no sirven y devuelve cuántos ha borrado. */
  int run() {
    var cutoff = clock.instant().minus(RETENTION);
    var total = 0;
    int deleted;
    do {
      deleted = tokens.deleteUnusableBefore(cutoff, batchSize);
      total += deleted;
    } while (deleted == batchSize);
    log.info(
        "Limpieza de sesiones: {} refresh tokens borrados (caducados o revocados hace más de {}"
            + " días)",
        total,
        RETENTION.toDays());
    return total;
  }
}
