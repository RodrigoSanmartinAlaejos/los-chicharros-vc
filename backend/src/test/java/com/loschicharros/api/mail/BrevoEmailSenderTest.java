package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** El cuerpo JSON que se manda a Brevo, contra un servidor falso y sin salir a internet. */
class BrevoEmailSenderTest {

  private static final String URL = MailConfig.BREVO_API + "/smtp/email";
  private static final EmailMessage MESSAGE =
      new EmailMessage("socio@example.com", "Bienvenida", "Hola", "<p>Hola</p>");

  private MockRestServiceServer server;

  private BrevoEmailSender sender(boolean sandbox) {
    var builder = RestClient.builder().baseUrl(MailConfig.BREVO_API);
    server = MockRestServiceServer.bindTo(builder).build();
    var properties =
        new MailProperties("brevo", "club@example.com", null, "clave-de-prueba", sandbox, null);
    return new BrevoEmailSender(builder.build(), properties);
  }

  @Test
  void shouldSendHtmlAndTextWithApiKeyAndSandboxHeaderInStaging() {
    var sender = sender(true);
    server
        .expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("api-key", "clave-de-prueba"))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "sender": {"name": "Los Chicharros V.C.", "email": "club@example.com"},
                      "to": [{"email": "socio@example.com"}],
                      "subject": "Bienvenida",
                      "textContent": "Hola",
                      "htmlContent": "<p>Hola</p>",
                      "headers": {"X-Sib-Sandbox": "drop"}
                    }
                    """,
                    JsonCompareMode.STRICT))
        .andRespond(withStatus(HttpStatus.CREATED));

    sender.send(MESSAGE);

    server.verify();
  }

  @Test
  void shouldSendWithoutSandboxOrHtmlWhenNotNeeded() {
    var sender = sender(false);
    server
        .expect(requestTo(URL))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "sender": {"name": "Los Chicharros V.C.", "email": "club@example.com"},
                      "to": [{"email": "socio@example.com"}],
                      "subject": "Bienvenida",
                      "textContent": "Hola"
                    }
                    """,
                    JsonCompareMode.STRICT))
        .andRespond(withStatus(HttpStatus.CREATED));

    sender.send(new EmailMessage("socio@example.com", "Bienvenida", "Hola"));

    server.verify();
  }

  @Test
  void shouldThrowWhenBrevoRejectsEmail() {
    var sender = sender(false);
    server.expect(requestTo(URL)).andRespond(withBadRequest());

    assertThatThrownBy(() -> sender.send(MESSAGE)).isInstanceOf(HttpClientErrorException.class);
  }
}
