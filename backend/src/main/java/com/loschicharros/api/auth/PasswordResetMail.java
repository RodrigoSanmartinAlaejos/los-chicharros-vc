package com.loschicharros.api.auth;

import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.WebProperties;
import com.loschicharros.api.mail.MailService;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Email para recuperar la contraseña (H24): enlace a {@code /nueva-contrasena?token=…} y caducidad
 * en hora de Canarias. Se envía después del commit y un fallo nunca cambia la respuesta (RNF-41).
 */
@Component
class PasswordResetMail {

  static final String SUBJECT = "Recupera tu contraseña de Los Chicharros V.C.";
  static final String TEMPLATE = "recuperar-contrasena";

  private static final Logger log = LoggerFactory.getLogger(PasswordResetMail.class);
  private static final DateTimeFormatter EXPIRES =
      DateTimeFormatter.ofPattern("d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es"))
          .withZone(ClubTime.ZONE);

  private final MailService mail;
  private final WebProperties web;

  PasswordResetMail(MailService mail, WebProperties web) {
    this.mail = mail;
    this.web = web;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void send(PasswordResetIssued reset) {
    try {
      mail.send(
          reset.email(),
          SUBJECT,
          TEMPLATE,
          Map.of(
              "nombre", reset.firstName(),
              "enlace", web.link("/nueva-contrasena?token=" + reset.token()),
              "caduca", EXPIRES.format(reset.expiresAt())));
    } catch (RuntimeException e) {
      // Sin el destinatario ni el token: solo el tipo de error
      log.warn("No se ha podido preparar el email de recuperación: {}", e.getClass().getName());
    }
  }
}
