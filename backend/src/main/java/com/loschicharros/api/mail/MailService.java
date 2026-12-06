package com.loschicharros.api.mail;

import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientResponseException;

/**
 * Envía los emails de la web a partir de sus plantillas. La plantilla se rellena en el hilo de la
 * petición y el envío va en segundo plano: un email que no se puede enviar deja un {@code WARN} en
 * el log, sin el destinatario ni el contenido, y la petición del usuario termina bien (RNF-41).
 */
public class MailService implements AutoCloseable {

  /** Emails que pueden esperar a la vez; si hay más, los nuevos no se envían. */
  static final int QUEUE_SIZE = 100;

  private static final Logger log = LoggerFactory.getLogger(MailService.class);

  private final MailTemplates templates;
  private final EmailSender sender;
  private final Executor executor;

  MailService(MailTemplates templates, EmailSender sender, Executor executor) {
    this.templates = templates;
    this.sender = sender;
    this.executor = executor;
  }

  /**
   * Envía el email {@code template} (por ejemplo {@code prueba}: {@code templates/mail/prueba.html}
   * y {@code prueba.txt}) a {@code to}.
   */
  public void send(String to, String subject, String template, Map<String, Object> variables) {
    var message = templates.render(to, subject, template, variables);
    executor.execute(() -> deliver(template, message));
  }

  private void deliver(String template, EmailMessage message) {
    try {
      sender.send(message);
      log.debug("Email «{}» enviado", template);
    } catch (RuntimeException e) {
      log.warn("No se ha podido enviar el email «{}»: {}", template, reason(e));
    }
  }

  /** El motivo sin el mensaje de la excepción, que puede llevar el email del destinatario. */
  private static String reason(RuntimeException e) {
    if (e instanceof RestClientResponseException response) {
      return "HTTP " + response.getStatusCode().value();
    }
    return e.getClass().getSimpleName();
  }

  /**
   * Un único hilo virtual con una cola de {@link #QUEUE_SIZE} emails: se envían de uno en uno, sin
   * quitar hilos a las peticiones.
   */
  static ExecutorService backgroundExecutor() {
    return new ThreadPoolExecutor(
        1,
        1,
        0,
        TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(QUEUE_SIZE),
        Thread.ofVirtual().name("mail-", 0).factory(),
        (task, pool) ->
            log.warn("Hay {} emails esperando: el nuevo no se envía", pool.getQueue().size()));
  }

  /** Al parar la API, espera unos segundos a que salgan los emails que quedan en la cola. */
  @Override
  public void close() throws InterruptedException {
    if (executor instanceof ExecutorService service) {
      service.shutdown();
      if (!service.awaitTermination(10, TimeUnit.SECONDS)) {
        log.warn("La API se ha parado con emails sin enviar");
      }
    }
  }
}
