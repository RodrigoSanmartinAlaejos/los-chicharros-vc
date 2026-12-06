package com.loschicharros.api.support.probe;

import com.loschicharros.api.mail.MailService;
import java.util.Map;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint que solo existe en los tests: envía el email de prueba, como hará una petición real
 * (invitación, recuperar contraseña) desde la fase 2. Lo registra {@code AbstractIntegrationTest}.
 */
@TestComponent
@RestController
public class MailProbeController {

  private final MailService mailService;

  public MailProbeController(MailService mailService) {
    this.mailService = mailService;
  }

  @PostMapping("/test/probes/mail")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void send(@RequestParam String to) {
    mailService.send(to, "Email de prueba", "prueba", Map.of("entorno", "test"));
  }
}
