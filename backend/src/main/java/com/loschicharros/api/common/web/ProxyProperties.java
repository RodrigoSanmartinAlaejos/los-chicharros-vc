package com.loschicharros.api.common.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Secreto que comparten la API y el servidor SSR ({@code app.proxy.secret}, variable {@code
 * PROXY_SECRET}). Vacío en local, donde la IP real ya llega por {@code X-Forwarded-For}.
 *
 * @param secret secreto compartido, de 32 caracteres o más; vacío para no aceptar {@code
 *     X-Client-IP}
 */
@ConfigurationProperties("app.proxy")
public record ProxyProperties(String secret) {

  static final int MIN_SECRET_LENGTH = 32;

  public ProxyProperties {
    secret = secret == null ? "" : secret.strip();
    if (!secret.isEmpty() && secret.length() < MIN_SECRET_LENGTH) {
      throw new IllegalStateException(
          "PROXY_SECRET debe tener al menos " + MIN_SECRET_LENGTH + " caracteres");
    }
  }

  /** {@code true} si hay secreto y, por tanto, se acepta {@code X-Client-IP}. */
  public boolean enabled() {
    return !secret.isEmpty();
  }
}
