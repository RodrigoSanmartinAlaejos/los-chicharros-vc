package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.loschicharros.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * Un email que no se puede enviar no hace fallar la petición que lo pide (RNF-41). La petición es
 * {@code POST /test/probes/mail} de {@code MailProbeController}, que solo existe en los tests.
 */
@ExtendWith(OutputCaptureExtension.class)
class MailDeliveryIT extends AbstractIntegrationTest {

  private static final String TO = "socio@example.com";

  @Test
  void shouldSendTemplateWithHtmlAndTextVersions() throws Exception {
    // Cuando
    mockMvc.perform(post("/test/probes/mail").param("to", TO)).andExpect(status().isNoContent());

    // Entonces
    assertThat(emailSender.sent())
        .singleElement()
        .satisfies(message -> {
          assertThat(message.to()).isEqualTo(TO);
          assertThat(message.subject()).isEqualTo("Email de prueba");
          assertThat(message.html()).contains("<strong>test</strong>");
          assertThat(message.text()).contains("desde el entorno test.");
        });
  }

  @Test
  void shouldFinishRequestWhenSendingFails(CapturedOutput output) throws Exception {
    // Dado
    emailSender.failWith(new IllegalStateException("Brevo no responde para " + TO));

    // Cuando
    mockMvc.perform(post("/test/probes/mail").param("to", TO)).andExpect(status().isNoContent());

    // Entonces
    assertThat(emailSender.sent()).isEmpty();
    assertThat(output)
        .contains("No se ha podido enviar el email «prueba»: IllegalStateException")
        .doesNotContain(TO);
  }
}
