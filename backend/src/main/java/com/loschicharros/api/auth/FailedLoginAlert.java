package com.loschicharros.api.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.WebProperties;
import com.loschicharros.api.mail.MailService;
import com.loschicharros.api.users.User;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Aviso por email al dueño de una cuenta cuando su acceso se bloquea por intentos fallidos (H25):
 * la fecha en hora de Canarias y un enlace para recuperar la contraseña, sin la IP ni la contraseña
 * probada (RNF-21). Como mucho uno por cuenta cada {@code blockDuration} (15 minutos, RNF-42),
 * aunque fallen desde otra IP. Lo que ya se avisó vive en memoria, como los contadores de {@link
 * LoginAttempts}, y se pierde al reiniciar la API.
 */
@Component
public class FailedLoginAlert {

  static final String SUBJECT = "Intentos de entrar en tu cuenta de Los Chicharros V.C.";
  static final String TEMPLATE = "intentos-fallidos";

  private static final Logger log = LoggerFactory.getLogger(FailedLoginAlert.class);
  private static final DateTimeFormatter WHEN =
      DateTimeFormatter.ofPattern("d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es"))
          .withZone(ClubTime.ZONE);

  private final MailService mail;
  private final WebProperties web;
  private final Clock clock;
  private final Cache<Long, Instant> alerted;

  @Autowired
  FailedLoginAlert(MailService mail, WebProperties web, LoginProtectionProperties properties) {
    this(mail, web, properties, Clock.systemUTC());
  }

  FailedLoginAlert(
      MailService mail, WebProperties web, LoginProtectionProperties properties, Clock clock) {
    this.mail = mail;
    this.web = web;
    this.clock = clock;
    this.alerted =
        Caffeine.newBuilder()
            .expireAfterWrite(properties.blockDuration())
            .ticker(() -> clock.millis() * 1_000_000)
            .maximumSize(100_000)
            .build();
  }

  /** Avisa a la cuenta, salvo que ya se le avisara hace menos de 15 minutos. */
  void send(User user) {
    var now = clock.instant();
    if (alerted.asMap().putIfAbsent(user.getId(), now) != null) {
      return;
    }
    var firstName = user.getPerson() == null ? "" : user.getPerson().getFirstName();
    try {
      mail.send(
          user.getEmail(),
          SUBJECT,
          TEMPLATE,
          Map.of(
              "nombre", firstName,
              "cuando", WHEN.format(now),
              "enlace", web.link("/recuperar-contrasena")));
      log.info("Aviso de intentos fallidos enviado al usuario {}", user.getId());
    } catch (RuntimeException e) {
      log.warn(
          "No se ha podido preparar el aviso de intentos fallidos: {}", e.getClass().getName());
    }
  }

  /** Olvida los avisos enviados (lo usan los tests para empezar de cero). */
  public void clear() {
    alerted.invalidateAll();
  }
}
