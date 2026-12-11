package com.loschicharros.api.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.AccountTokenRepository;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * La limpieza diaria borra los refresh tokens (#218) y los tokens de cuenta (H22) que ya no sirven
 * y deja el resto.
 */
@ExtendWith(OutputCaptureExtension.class)
class TokenCleanupIT extends AbstractIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-06T04:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final String EMAIL = "socia@example.com";

  @Autowired private RefreshTokenRepository tokens;
  @Autowired private AccountTokenRepository accountTokens;
  @Autowired private JdbcTemplate jdbc;

  private long userId;

  @BeforeEach
  void createUser() {
    userId = authTokens.createUser(EMAIL, "contrasena-de-la-socia", true);
  }

  @Test
  void shouldDeleteOnlyTokensExpiredOrRevokedMoreThanSevenDaysAgo(CapturedOutput output) {
    // Dado
    insert("caducado-hace-8-dias", NOW.minus(days(8)), null);
    insert("revocado-hace-8-dias", NOW.minus(days(8)), NOW.minus(days(8)));
    insert("caducado-hace-6-dias", NOW.minus(days(6)), null);
    // Recién usado: se guarda para detectar si alguien lo reutiliza
    insert("revocado-hace-1-hora", NOW.plus(Duration.ofHours(1)), NOW.minus(Duration.ofHours(1)));
    insert("en-uso", NOW.plus(Duration.ofHours(2)), null);

    // Cuando
    var deleted = new TokenCleanup(tokens, accountTokens, CLOCK, TokenCleanup.BATCH_SIZE).run();

    // Entonces
    assertThat(deleted).isEqualTo(2);
    assertThat(jdbc.queryForList("SELECT token_hash FROM refresh_tokens", String.class))
        .containsExactlyInAnyOrder(
            hash("caducado-hace-6-dias"), hash("revocado-hace-1-hora"), hash("en-uso"));
    assertThat(output)
        .contains("Limpieza de sesiones: 2 refresh tokens borrados")
        .doesNotContain(EMAIL);
  }

  @Test
  void shouldDeleteInBatchesUntilNothingIsLeft() {
    // Dado
    for (var i = 0; i < 5; i++) {
      insert("viejo-" + i, NOW.minus(days(30)), null);
    }
    insert("en-uso", NOW.plus(Duration.ofHours(2)), null);

    // Cuando: lotes de 2, así que hacen falta tres
    var deleted = new TokenCleanup(tokens, accountTokens, CLOCK, 2).run();

    // Entonces
    assertThat(deleted).isEqualTo(5);
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM refresh_tokens", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void shouldDeleteAccountTokensExpiredOrUsedMoreThanThirtyDaysAgo(CapturedOutput output) {
    // Dado
    insertAccountToken("caducado-hace-31-dias", NOW.minus(days(31)), null);
    insertAccountToken("usado-hace-31-dias", NOW.plus(days(1)), NOW.minus(days(31)));
    insertAccountToken("caducado-hace-29-dias", NOW.minus(days(29)), null);
    insertAccountToken("pendiente", NOW.plus(days(6)), null);

    // Cuando
    new TokenCleanup(tokens, accountTokens, CLOCK, TokenCleanup.BATCH_SIZE).run();

    // Entonces
    assertThat(jdbc.queryForList("SELECT token_hash FROM account_tokens", String.class))
        .containsExactlyInAnyOrder(hash("caducado-hace-29-dias"), hash("pendiente"));
    assertThat(output).contains("Limpieza de invitaciones: 2 tokens de cuenta borrados");
  }

  private void insertAccountToken(String name, Instant expiresAt, Instant usedAt) {
    jdbc.update(
        "INSERT INTO account_tokens (user_id, type, token_hash, created_at, expires_at, used_at)"
            + " VALUES (?, 'INVITATION', ?, ?, ?, ?)",
        userId,
        hash(name),
        Timestamp.from(expiresAt.minus(days(7))),
        Timestamp.from(expiresAt),
        usedAt == null ? null : Timestamp.from(usedAt));
  }

  private void insert(String name, Instant expiresAt, Instant revokedAt) {
    jdbc.update(
        "INSERT INTO refresh_tokens"
            + " (user_id, token_hash, created_at, expires_at, session_expires_at, revoked_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        userId,
        hash(name),
        Timestamp.from(expiresAt.minus(Duration.ofHours(2))),
        Timestamp.from(expiresAt),
        Timestamp.from(expiresAt.plus(days(1))),
        revokedAt == null ? null : Timestamp.from(revokedAt));
  }

  /** Un valor de 64 caracteres distinto por token, como el SHA-256 que guarda la API. */
  private static String hash(String name) {
    return String.format("%-64s", name).replace(' ', '0');
  }

  private static Duration days(long days) {
    return Duration.ofDays(days);
  }
}
