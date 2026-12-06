package com.loschicharros.api.mail;

import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cómo se envían los emails ({@code app.mail.*}).
 *
 * @param sender {@code smtp} (Mailpit, en {@code dev}), {@code brevo} ({@code staging} y {@code
 *     prod}) o {@code test} (en memoria, en los tests); sale de {@code MAIL_SENDER}
 * @param from remitente, {@code MAIL_FROM}: con Brevo, el email verificado en su panel
 * @param fromName nombre del remitente
 * @param apiKey {@code MAIL_API_KEY}: la clave de API de Brevo de este entorno
 * @param sandbox modo de pruebas de Brevo: procesa la petición pero no entrega el email (RNF-43)
 * @param testTo {@code MAIL_TEST_TO}: si tiene un email, se le envía un email de prueba al arrancar
 */
@ConfigurationProperties("app.mail")
public record MailProperties(
    String sender, String from, String fromName, String apiKey, boolean sandbox, String testTo) {

  static final String SMTP = "smtp";
  static final String BREVO = "brevo";
  static final String TEST = "test";
  private static final Set<String> SENDERS = Set.of(SMTP, BREVO, TEST);
  private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
  private static final Pattern WHITESPACE = Pattern.compile("\\s");

  public MailProperties {
    if (sender == null || !SENDERS.contains(sender)) {
      throw new IllegalStateException(
          "MAIL_SENDER tiene que ser smtp (Mailpit) o brevo, y es «" + sender + "»");
    }
    if (BREVO.equals(sender)) {
      if (apiKey == null || apiKey.isBlank()) {
        throw new IllegalStateException(
            "Con MAIL_SENDER=brevo hace falta MAIL_API_KEY: créala en Brevo, en «SMTP & API» →"
                + " «API Keys»");
      }
      if (WHITESPACE.matcher(apiKey).find()) {
        throw new IllegalStateException(
            "MAIL_API_KEY tiene espacios o saltos de línea: vuelve a escribirla en una sola línea");
      }
      if (from == null || !EMAIL.matcher(from).matches()) {
        throw new IllegalStateException(
            "Con MAIL_SENDER=brevo hace falta MAIL_FROM: el email del remitente verificado en Brevo");
      }
    }
    if (from == null || from.isBlank()) {
      from = "web@loschicharros.test";
    }
    if (fromName == null || fromName.isBlank()) {
      fromName = "Los Chicharros V.C.";
    }
  }

  /** Sin la clave: así no aparece en ningún log aunque alguien registre la configuración. */
  @Override
  public String toString() {
    return "MailProperties[sender=" + sender + ", sandbox=" + sandbox + "]";
  }
}
