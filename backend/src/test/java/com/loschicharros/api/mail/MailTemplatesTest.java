package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Cada email sale de su plantilla en HTML y en texto, con los datos escapados en el HTML. */
class MailTemplatesTest {

  private final MailTemplates templates = new MailTemplates();

  @Test
  void shouldRenderHtmlAndTextVersions() {
    var message =
        templates.render("socio@example.com", "Asunto", "prueba", Map.of("entorno", "staging"));

    assertThat(message.to()).isEqualTo("socio@example.com");
    assertThat(message.subject()).isEqualTo("Asunto");
    assertThat(message.html())
        .startsWith("<!DOCTYPE html>")
        .contains("<title>Asunto</title>", "Los Chicharros V.C.", "#12394a")
        .contains("<strong>staging</strong>")
        .doesNotContain("xmlns:th", "th:text", "th:fragment", "Contenido del email");
    assertThat(message.text())
        .startsWith("Email de prueba")
        .contains("desde el entorno staging.", "no respondas a esta dirección")
        .doesNotContain("<", "th:insert");
  }

  @Test
  void shouldEscapeVariablesInHtml() {
    var message = templates.render("a@example.com", "x", "prueba", Map.of("entorno", "<b>dev</b>"));

    assertThat(message.html()).contains("&lt;b&gt;dev&lt;/b&gt;").doesNotContain("<b>dev");
    assertThat(message.text()).contains("<b>dev</b>");
  }
}
