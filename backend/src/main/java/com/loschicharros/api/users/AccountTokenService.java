package com.loschicharros.api.users;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tokens de cuenta de un solo uso (invitación y recuperación de la contraseña): 32 bytes aleatorios
 * en Base64 URL, de los que la base solo guarda el SHA-256 (RNF-37). Emitir uno anula los
 * anteriores del mismo tipo y la misma cuenta.
 */
@Service
@Transactional(readOnly = true)
public class AccountTokenService {

  private static final int TOKEN_BYTES = 32;

  private final AccountTokenRepository tokens;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  @Autowired
  public AccountTokenService(AccountTokenRepository tokens) {
    this(tokens, Clock.systemUTC());
  }

  AccountTokenService(AccountTokenRepository tokens, Clock clock) {
    this.tokens = tokens;
    this.clock = clock;
  }

  /**
   * Emite un token nuevo para la cuenta y anula los anteriores del mismo tipo que seguían sin usar.
   *
   * @param user cuenta del token
   * @param type para qué sirve; de él sale cuánto dura
   * @return el token en claro, para el enlace del email, y cuándo caduca
   */
  @Transactional
  public IssuedToken issue(User user, AccountTokenType type) {
    var now = now();
    tokens.voidUnused(user.getId(), type, now);
    var raw = newRawToken();
    var expiresAt = now.plus(type.validity());
    tokens.save(new AccountToken(user, type, hash(raw), now, expiresAt));
    return new IssuedToken(raw, expiresAt);
  }

  /**
   * Usa un token: si todavía sirve y su cuenta puede usarlo, lo marca como usado y devuelve la
   * cuenta. Un token que no existe, caducado, usado o anulado, o de una cuenta desactivada o
   * borrada, da lo mismo: vacío, sin decir por qué (RNF-38).
   *
   * @param rawToken token en claro del enlace
   * @param type tipo que se espera
   * @return la cuenta del token, o vacío si no sirve
   */
  @Transactional
  public Optional<User> consume(String rawToken, AccountTokenType type) {
    if (rawToken == null || rawToken.isBlank()) {
      return Optional.empty();
    }
    var now = now();
    return tokens
        .findByTokenHashAndType(hash(rawToken), type)
        .filter(token -> token.isUsable(now))
        .filter(token -> token.getUser().isActive() && !token.getUser().isDeleted())
        .map(token -> {
          token.markUsed(now);
          return token.getUser();
        });
  }

  /**
   * Cuándo caduca el token de ese tipo que todavía sirve de cada cuenta. Las cuentas sin ninguno no
   * aparecen.
   *
   * @param userIds cuentas que se consultan
   * @param type tipo de token
   * @return la caducidad por id de cuenta
   */
  public Map<Long, Instant> usableExpirations(Collection<Long> userIds, AccountTokenType type) {
    if (userIds.isEmpty()) {
      return Map.of();
    }
    return tokens.findUsable(userIds, type, now()).stream()
        .collect(
            Collectors.toMap(
                token -> token.getUser().getId(), AccountToken::getExpiresAt, this::later));
  }

  /** SHA-256 del token en hexadecimal: lo que se guarda y se busca en la base. */
  public static String hash(String rawToken) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 no está disponible", e);
    }
  }

  private String newRawToken() {
    var bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }

  private Instant later(Instant a, Instant b) {
    return a.isAfter(b) ? a : b;
  }

  /**
   * Token recién emitido.
   *
   * @param value token en claro: solo viaja en el enlace del email
   * @param expiresAt cuándo caduca
   */
  public record IssuedToken(String value, Instant expiresAt) {}
}
