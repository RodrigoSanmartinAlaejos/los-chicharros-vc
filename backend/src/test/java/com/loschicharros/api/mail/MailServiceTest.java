package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

/** El envío va en segundo plano y un fallo solo deja un WARN sin datos personales (RNF-41). */
@ExtendWith(OutputCaptureExtension.class)
class MailServiceTest {

  private static final String TO = "socio@example.com";
  private static final Map<String, Object> VARIABLES = Map.of("entorno", "dev");

  @Test
  void shouldSendInBackgroundAndWaitForQueueWhenClosing() throws Exception {
    // Dado
    var sent = new CopyOnWriteArrayList<String>();
    var threads = new CopyOnWriteArrayList<Boolean>();
    EmailSender sender =
        message -> {
          threads.add(Thread.currentThread().isVirtual());
          sent.add(message.to());
        };

    // Cuando
    try (var service =
        new MailService(new MailTemplates(), sender, MailService.backgroundExecutor())) {
      service.send(TO, "Prueba", "prueba", VARIABLES);
      service.send("otro@example.com", "Prueba", "prueba", VARIABLES);
    }

    // Entonces
    assertThat(sent).containsExactly(TO, "otro@example.com");
    assertThat(threads).containsOnly(true);
  }

  @Test
  void shouldLogWarningWithoutRecipientWhenSendingFails(CapturedOutput output) {
    // Dado
    EmailSender sender =
        message -> {
          throw new IllegalStateException("Fallo al enviar a " + message.to());
        };
    var service = new MailService(new MailTemplates(), sender, Runnable::run);

    // Cuando
    service.send(TO, "Prueba", "prueba", VARIABLES);

    // Entonces
    assertThat(output)
        .contains("WARN", "No se ha podido enviar el email «prueba»: IllegalStateException")
        .doesNotContain(TO);
  }

  @Test
  void shouldLogOnlyStatusWhenBrevoRejectsEmail(CapturedOutput output) {
    // Dado
    EmailSender sender =
        message -> {
          throw HttpClientErrorException.create(
              HttpStatus.BAD_REQUEST,
              "Bad Request",
              null,
              ("{\"message\":\"" + message.to() + " no es válido\"}").getBytes(),
              null);
        };
    var service = new MailService(new MailTemplates(), sender, Runnable::run);

    // Cuando
    service.send(TO, "Prueba", "prueba", VARIABLES);

    // Entonces
    assertThat(output)
        .contains("No se ha podido enviar el email «prueba»: HTTP 400")
        .doesNotContain(TO);
  }

  @Test
  void shouldNotWaitWhenRunningInSameThread() throws Exception {
    var sent = new CopyOnWriteArrayList<EmailMessage>();
    var service = new MailService(new MailTemplates(), sent::add, Runnable::run);

    service.send(TO, "Prueba", "prueba", VARIABLES);
    service.close();

    assertThat(sent).extracting(EmailMessage::subject).isEqualTo(List.of("Prueba"));
  }
}
