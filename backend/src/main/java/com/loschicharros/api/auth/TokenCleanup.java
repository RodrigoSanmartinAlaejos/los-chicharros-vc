package com.loschicharros.api.auth;

import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.users.AccountTokenRepository;
import java.time.Clock;
import java.time.Duration;
import java.util.function.IntUnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Borra los refresh tokens que ya no sirven: caducados o revocados hace más de {@link #RETENTION}
 * (#218). Hasta entonces se guardan, para detectar la reutilización de un token robado. También
 * borra los tokens de cuenta (invitaciones y recuperación de la contraseña) caducados o usados hace
 * más de {@link #ACCOUNT_TOKEN_RETENTION} (H22).
 *
 * <p>Se ejecuta cada día a las 04:00 de Canarias y también al arrancar: en Render la API se duerme
 * a los 15 minutos sin peticiones, y a las 04:00 puede no estar despierta. Borra por lotes de
 * {@link #BATCH_SIZE}, cada uno en su transacción, para no hacer una transacción enorme en TiDB.
 */
@Component
class TokenCleanup {

  static final Duration RETENTION = Duration.ofDays(7);
  static final Duration ACCOUNT_TOKEN_RETENTION = Duration.ofDays(30);
  static final int BATCH_SIZE = 1000;

  private static final Logger log = LoggerFactory.getLogger(TokenCleanup.class);

  private final RefreshTokenRepository tokens;
  private final AccountTokenRepository accountTokens;
  private final Clock clock;
  private final int batchSize;

  @Autowired
  TokenCleanup(RefreshTokenRepository tokens, AccountTokenRepository accountTokens) {
    this(tokens, accountTokens, Clock.systemUTC(), BATCH_SIZE);
  }

  TokenCleanup(
      RefreshTokenRepository tokens,
      AccountTokenRepository accountTokens,
      Clock clock,
      int batchSize) {
    this.tokens = tokens;
    this.accountTokens = accountTokens;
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

  /** Borra los tokens que ya no sirven y devuelve cuántos refresh tokens ha borrado. */
  int run() {
    var now = clock.instant();
    var total = deleteInBatches(limit -> tokens.deleteUnusableBefore(now.minus(RETENTION), limit));
    log.info(
        "Limpieza de sesiones: {} refresh tokens borrados (caducados o revocados hace más de {}"
            + " días)",
        total,
        RETENTION.toDays());
    var accounts =
        deleteInBatches(
            limit -> accountTokens.deleteUnusableBefore(now.minus(ACCOUNT_TOKEN_RETENTION), limit));
    log.info(
        "Limpieza de invitaciones: {} tokens de cuenta borrados (caducados o usados hace más de {}"
            + " días)",
        accounts,
        ACCOUNT_TOKEN_RETENTION.toDays());
    return total;
  }

  /** Repite el borrado por lotes hasta que un lote sale incompleto, y devuelve el total. */
  private int deleteInBatches(IntUnaryOperator deleteBatch) {
    var total = 0;
    int deleted;
    do {
      deleted = deleteBatch.applyAsInt(batchSize);
      total += deleted;
    } while (deleted == batchSize);
    return total;
  }
}
