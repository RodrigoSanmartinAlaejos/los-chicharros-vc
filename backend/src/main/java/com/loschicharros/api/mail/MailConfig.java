package com.loschicharros.api.mail;

import java.time.Duration;
import java.util.concurrent.Executor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

/**
 * Elige el {@link EmailSender} según {@code app.mail.sender} (reglas técnicas, regla 14 de Java):
 * SMTP contra Mailpit en {@code dev} y la API HTTP de Brevo en {@code staging} y {@code prod}. En
 * los tests ({@code test}) no se crea ninguno: lo pone {@code RecordingEmailSender}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MailProperties.class)
class MailConfig {

  static final String BREVO_API = "https://api.brevo.com/v3";
  private static final String PROPERTY = "app.mail.sender";

  @Bean
  @ConditionalOnProperty(name = PROPERTY, havingValue = MailProperties.SMTP)
  SmtpEmailSender smtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
    return new SmtpEmailSender(mailSender, properties.from(), properties.fromName());
  }

  @Bean
  @ConditionalOnProperty(name = PROPERTY, havingValue = MailProperties.BREVO)
  BrevoEmailSender brevoEmailSender(MailProperties properties) {
    // Sin tiempos límite, un Brevo que no contesta dejaría el hilo de los emails parado
    var requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Duration.ofSeconds(5));
    requestFactory.setReadTimeout(Duration.ofSeconds(15));
    var http = RestClient.builder().baseUrl(BREVO_API).requestFactory(requestFactory).build();
    return new BrevoEmailSender(http, properties);
  }

  /**
   * En los tests el email se envía en el mismo hilo, para comprobarlo sin esperas; en el resto, en
   * segundo plano ({@link MailService#backgroundExecutor()}).
   */
  @Bean(destroyMethod = "close")
  MailService mailService(EmailSender sender, MailProperties properties) {
    Executor executor =
        MailProperties.TEST.equals(properties.sender())
            ? Runnable::run
            : MailService.backgroundExecutor();
    return new MailService(new MailTemplates(), sender, executor);
  }
}
