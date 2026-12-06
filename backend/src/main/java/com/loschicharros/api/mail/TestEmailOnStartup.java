package com.loschicharros.api.mail;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Con {@code MAIL_TEST_TO}, envía un email de prueba al arrancar: en local llega a Mailpit, y en
 * {@code staging} sirve para ver que Brevo acepta la clave y el remitente (si no, sale un {@code
 * WARN} en el log). Sin la variable no hace nada.
 */
@Component
class TestEmailOnStartup implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(TestEmailOnStartup.class);

  private final MailService mailService;
  private final MailProperties properties;
  private final Environment environment;

  TestEmailOnStartup(MailService mailService, MailProperties properties, Environment environment) {
    this.mailService = mailService;
    this.properties = properties;
    this.environment = environment;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (properties.testTo() == null || properties.testTo().isBlank()) {
      return;
    }
    var profiles = String.join(", ", environment.getActiveProfiles());
    mailService.send(
        properties.testTo(),
        "Email de prueba de Los Chicharros V.C.",
        "prueba",
        Map.of("entorno", profiles.isEmpty() ? "dev" : profiles));
    log.info("Email de prueba en camino (MAIL_TEST_TO)");
  }
}
