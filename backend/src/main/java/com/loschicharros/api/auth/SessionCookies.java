package com.loschicharros.api.auth;

import java.time.Duration;
import java.time.Instant;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * La cookie {@code refresh_token}: {@code HttpOnly}, {@code SameSite=Strict} y solo para {@code
 * /api/v1/auth} (H10). La usan el login y la renovación y, desde H29, el cambio de contraseña, que
 * abre una sesión nueva para el navegador que la cambia.
 */
@Component
public class SessionCookies {

  /** Nombre de la cookie. */
  public static final String NAME = "refresh_token";

  /** Ruta de la cookie: el navegador solo la manda a la autenticación. */
  public static final String PATH = "/api/v1/auth";

  private final SessionProperties session;

  SessionCookies(SessionProperties session) {
    this.session = session;
  }

  /**
   * Cookie con el refresh token, que caduca a la vez que él.
   *
   * @param refreshToken token en claro
   * @param expiresAt cuándo caduca
   * @return la cookie para la cabecera {@code Set-Cookie}
   */
  public ResponseCookie of(String refreshToken, Instant expiresAt) {
    // Redondeado hacia arriba al segundo: el token caduca justo cuando la cookie
    var millis = Duration.between(Instant.now(), expiresAt).toMillis();
    return cookie(refreshToken, Duration.ofSeconds(Math.max(0, (millis + 999) / 1000)));
  }

  /**
   * Cookie vacía que el navegador borra.
   *
   * @return la cookie para la cabecera {@code Set-Cookie}
   */
  public ResponseCookie cleared() {
    return cookie("", Duration.ZERO);
  }

  private ResponseCookie cookie(String value, Duration maxAge) {
    return ResponseCookie.from(NAME, value)
        .httpOnly(true)
        .secure(session.cookieSecure())
        .sameSite("Strict")
        .path(PATH)
        .maxAge(maxAge)
        .build();
  }
}
