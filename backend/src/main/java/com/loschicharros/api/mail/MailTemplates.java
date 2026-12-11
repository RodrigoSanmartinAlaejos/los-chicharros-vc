package com.loschicharros.api.mail;

import java.util.Locale;
import java.util.Map;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Plantillas Thymeleaf de {@code templates/mail/}: cada email tiene su versión HTML ({@code
 * <nombre>.html}, sobre {@code base.html}) y la de texto ({@code <nombre>.txt}, con {@code
 * pie.txt}). No usa el Thymeleaf de Spring MVC: la API no devuelve páginas.
 */
class MailTemplates {

  private static final Locale SPANISH = Locale.forLanguageTag("es");

  private final TemplateEngine html = engine(TemplateMode.HTML, ".html");
  private final TemplateEngine text = engine(TemplateMode.TEXT, ".txt");

  /** El email {@code template} con sus variables; el asunto también está en {@code subject}. */
  EmailMessage render(String to, String subject, String template, Map<String, Object> variables) {
    var context = new Context(SPANISH, variables);
    context.setVariable("subject", subject);
    return new EmailMessage(
        to, subject, text.process(template, context), html.process(template, context));
  }

  private static TemplateEngine engine(TemplateMode mode, String suffix) {
    var resolver = new ClassLoaderTemplateResolver();
    resolver.setPrefix("templates/mail/");
    resolver.setSuffix(suffix);
    resolver.setTemplateMode(mode);
    resolver.setCharacterEncoding("UTF-8");
    var engine = new TemplateEngine();
    engine.setTemplateResolver(resolver);
    return engine;
  }
}
