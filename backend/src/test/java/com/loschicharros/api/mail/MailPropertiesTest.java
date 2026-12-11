package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** La API no arranca con una configuración de emails que no sirve, y dice qué falta. */
class MailPropertiesTest {

  @Test
  void shouldExplainWhatIsMissingWhenStarting() {
    assertThatThrownBy(() -> new MailProperties("sendgrid", null, null, null, false, null))
        .hasMessage("MAIL_SENDER tiene que ser smtp (Mailpit) o brevo, y es «sendgrid»");
    assertThatThrownBy(
            () -> new MailProperties("brevo", "club@example.com", null, " ", false, null))
        .hasMessageStartingWith("Con MAIL_SENDER=brevo hace falta MAIL_API_KEY");
    assertThatThrownBy(() -> new MailProperties("brevo", "", null, "xkeysib-1", false, null))
        .hasMessageStartingWith("Con MAIL_SENDER=brevo hace falta MAIL_FROM");
  }

  @Test
  void shouldRejectApiKeyPastedWithLineBreakWithoutShowingIt() {
    assertThatThrownBy(() ->
            new MailProperties(
                "brevo", "club@example.com", null, "\txkeysib-secreta\n", false, null))
        .hasMessageStartingWith("MAIL_API_KEY tiene espacios o saltos de línea")
        .message()
        .doesNotContain("xkeysib-secreta");
  }

  @Test
  void shouldUseDefaultSenderInDevAndHideApiKey() {
    var dev = new MailProperties("smtp", "", "", null, false, null);
    var brevo = new MailProperties("brevo", "club@example.com", null, "xkeysib-1", true, null);

    assertThat(dev.from()).isEqualTo("web@loschicharros.test");
    assertThat(dev.fromName()).isEqualTo("Los Chicharros V.C.");
    assertThat(brevo.toString()).doesNotContain("xkeysib-1").contains("sandbox=true");
  }
}
