package com.loschicharros.api.mail;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Emails con la API HTTP de Brevo ({@code POST /v3/smtp/email}), para {@code staging} y {@code
 * prod}: Render gratuito bloquea los puertos SMTP. En {@code staging} va en modo de pruebas ({@code
 * app.mail.sandbox}): Brevo valida la petición pero no entrega el email (RNF-43).
 */
class BrevoEmailSender implements EmailSender {

  static final String SANDBOX_HEADER = "X-Sib-Sandbox";

  private final RestClient http;
  private final MailProperties properties;

  BrevoEmailSender(RestClient http, MailProperties properties) {
    this.http = http;
    this.properties = properties;
  }

  @Override
  public void send(EmailMessage message) {
    var body = new LinkedHashMap<String, Object>();
    body.put("sender", Map.of("name", properties.fromName(), "email", properties.from()));
    body.put("to", List.of(Map.of("email", message.to())));
    body.put("subject", message.subject());
    body.put("textContent", message.text());
    if (message.html() != null) {
      body.put("htmlContent", message.html());
    }
    if (properties.sandbox()) {
      body.put("headers", Map.of(SANDBOX_HEADER, "drop"));
    }
    http.post()
        .uri("/smtp/email")
        .header("api-key", properties.apiKey())
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .body(body)
        .retrieve()
        .toBodilessEntity();
  }
}
