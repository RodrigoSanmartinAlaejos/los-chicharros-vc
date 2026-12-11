package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** El email SMTP lleva el remitente del club y las versiones de texto y HTML. */
class SmtpEmailSenderTest {

  /** Guarda los mensajes en vez de conectarse a Mailpit. */
  private static final class CapturingMailSender extends JavaMailSenderImpl {
    private final List<MimeMessage> sent = new ArrayList<>();

    @Override
    public void send(MimeMessage... messages) {
      sent.addAll(List.of(messages));
    }
  }

  @Test
  void shouldSendTextAndHtmlAlternativesFromClub() throws Exception {
    // Dado
    var mailSender = new CapturingMailSender();
    var sender = new SmtpEmailSender(mailSender, "web@loschicharros.test", "Los Chicharros V.C.");

    // Cuando
    sender.send(new EmailMessage("socio@example.com", "Bienvenida", "Hola", "<p>Hola</p>"));

    // Entonces
    var message = mailSender.sent.getFirst();
    message.saveChanges();
    var from = (InternetAddress) message.getFrom()[0];
    assertThat(from.getAddress()).isEqualTo("web@loschicharros.test");
    assertThat(from.getPersonal()).isEqualTo("Los Chicharros V.C.");
    assertThat(message.getAllRecipients())
        .extracting(Object::toString)
        .containsExactly("socio@example.com");
    assertThat(message.getSubject()).isEqualTo("Bienvenida");
    assertThat(message.getContent()).isInstanceOf(MimeMultipart.class);
  }

  @Test
  void shouldSendPlainTextWhenThereIsNoHtml() throws Exception {
    var mailSender = new CapturingMailSender();
    var sender = new SmtpEmailSender(mailSender, "web@loschicharros.test", "Los Chicharros V.C.");

    sender.send(new EmailMessage("socio@example.com", "Aviso", "Solo texto"));

    assertThat(mailSender.sent.getFirst().getContent()).isEqualTo("Solo texto");
  }
}
