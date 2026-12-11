package com.loschicharros.api.mail;

import jakarta.mail.MessagingException;
import java.io.UnsupportedEncodingException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * Emails por SMTP, para {@code dev}: llegan a Mailpit ({@code docker compose up}), que los enseña
 * en http://localhost:8025 sin que salgan a internet. Con versión HTML, el email lleva las dos
 * (multipart/alternative) y el programa de correo elige.
 */
class SmtpEmailSender implements EmailSender {

  private final JavaMailSender mailSender;
  private final String from;
  private final String fromName;

  SmtpEmailSender(JavaMailSender mailSender, String from, String fromName) {
    this.mailSender = mailSender;
    this.from = from;
    this.fromName = fromName;
  }

  @Override
  public void send(EmailMessage message) {
    var mime = mailSender.createMimeMessage();
    try {
      var helper = new MimeMessageHelper(mime, message.html() != null, "UTF-8");
      helper.setFrom(from, fromName);
      helper.setTo(message.to());
      helper.setSubject(message.subject());
      if (message.html() != null) {
        helper.setText(message.text(), message.html());
      } else {
        helper.setText(message.text());
      }
    } catch (MessagingException | UnsupportedEncodingException e) {
      throw new MailPreparationException("No se ha podido preparar el email", e);
    }
    mailSender.send(mime);
  }
}
