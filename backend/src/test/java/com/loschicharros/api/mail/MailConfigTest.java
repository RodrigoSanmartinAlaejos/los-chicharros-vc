package com.loschicharros.api.mail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** Cada entorno arranca con su {@link EmailSender}, y sin la clave de Brevo no arranca. */
class MailConfigTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
          .withUserConfiguration(MailConfig.class);

  @Test
  void shouldUseMailpitInDev() {
    runner
        .withPropertyValues(
            "app.mail.sender=smtp", "spring.mail.host=localhost", "spring.mail.port=1025")
        .run(context -> {
          assertThat(context).hasSingleBean(SmtpEmailSender.class);
          assertThat(context).hasSingleBean(MailService.class);
        });
  }

  @Test
  void shouldUseBrevoInStagingAndProd() {
    runner
        .withPropertyValues(
            "app.mail.sender=brevo",
            "app.mail.from=club@example.com",
            "app.mail.api-key=xkeysib-prueba",
            "app.mail.sandbox=true")
        .run(context -> assertThat(context).hasSingleBean(BrevoEmailSender.class));
  }

  @Test
  void shouldNotStartWithBrevoWithoutApiKey() {
    runner
        .withPropertyValues("app.mail.sender=brevo", "app.mail.from=club@example.com")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("Con MAIL_SENDER=brevo hace falta MAIL_API_KEY"));
  }
}
