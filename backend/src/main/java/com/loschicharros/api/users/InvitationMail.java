package com.loschicharros.api.users;

import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.WebProperties;
import com.loschicharros.api.mail.MailService;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Email de la invitación (H22): saludo, enlace a {@code /invitacion?token=…} y caducidad en hora de
 * Canarias. Se envía después del commit y nunca hace fallar el alta (RNF-41): si no sale, el
 * administrador puede reenviarla.
 */
@Component
@EnableConfigurationProperties(WebProperties.class)
class InvitationMail {

  static final String SUBJECT = "Crea tu contraseña de Los Chicharros V.C.";
  static final String TEMPLATE = "invitacion";

  private static final Logger log = LoggerFactory.getLogger(InvitationMail.class);
  private static final DateTimeFormatter EXPIRES =
      DateTimeFormatter.ofPattern("d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es"))
          .withZone(ClubTime.ZONE);

  private final MailService mail;
  private final WebProperties web;

  InvitationMail(MailService mail, WebProperties web) {
    this.mail = mail;
    this.web = web;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void send(InvitationIssued invitation) {
    try {
      mail.send(
          invitation.email(),
          SUBJECT,
          TEMPLATE,
          Map.of(
              "nombre", invitation.firstName(),
              "enlace", web.link("/invitacion?token=" + invitation.token()),
              "caduca", EXPIRES.format(invitation.expiresAt())));
    } catch (RuntimeException e) {
      // Sin el destinatario ni el token: solo el tipo de error
      log.warn("No se ha podido preparar el email de la invitación: {}", e.getClass().getName());
    }
  }
}
