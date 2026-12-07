package com.loschicharros.api.common.web;

import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Dirección pública de la web ({@code app.web.public-url}, variable {@code PUBLIC_URL}), para los
 * enlaces de los emails: la invitación (H22) y, más adelante, la recuperación de la contraseña.
 *
 * @param publicUrl URL de la web, sin la barra final: {@code http://localhost:4200} en local y la
 *     de Render en {@code staging} y {@code prod}
 */
@ConfigurationProperties("app.web")
public record WebProperties(String publicUrl) {

  public WebProperties {
    publicUrl = publicUrl == null ? "" : publicUrl.strip();
    if (publicUrl.isEmpty()) {
      throw new IllegalStateException(
          "Falta PUBLIC_URL: la URL de la web, por ejemplo http://localhost:4200");
    }
    while (publicUrl.endsWith("/")) {
      publicUrl = publicUrl.substring(0, publicUrl.length() - 1);
    }
    if (!isWebUrl(publicUrl)) {
      throw new IllegalStateException(
          "PUBLIC_URL tiene que ser una URL http o https sin ruta, por ejemplo"
              + " http://localhost:4200, y es «"
              + publicUrl
              + "»");
    }
  }

  /** La URL de una página de la web: {@code link("/invitacion")}. */
  public String link(String path) {
    return publicUrl + path;
  }

  private static boolean isWebUrl(String value) {
    try {
      var uri = new URI(value);
      return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
          && uri.getHost() != null
          && (uri.getPath() == null || uri.getPath().isEmpty())
          && uri.getQuery() == null
          && uri.getFragment() == null;
    } catch (URISyntaxException e) {
      return false;
    }
  }
}
