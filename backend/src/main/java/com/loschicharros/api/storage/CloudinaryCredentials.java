package com.loschicharros.api.storage;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Las tres partes de {@code CLOUDINARY_URL} ({@code cloudinary://<api_key>:<api_secret>@<cloud>}).
 * El secreto nunca sale en un mensaje ni en {@link #toString()}.
 */
record CloudinaryCredentials(String apiKey, String apiSecret, String cloudName) {

  private static final Pattern URL = Pattern.compile("^cloudinary://([^:@/]+):([^@/]+)@([\\w-]+)$");

  static CloudinaryCredentials parse(String url) {
    if (url != null && (url.contains("<") || url.contains(">"))) {
      throw new IllegalStateException(
          "CLOUDINARY_URL todavía tiene el ejemplo de Cloudinary (<your_api_key>…): pon en su lugar"
              + " el API Key y el API Secret de tu clave, sin los signos < >");
    }
    var text = url == null ? "" : url.strip();
    // Un tabulador o un salto de línea pegados dentro (pasó en prod, #94) llegaban a Cloudinary
    // con la clave y cada subida daba 401 «Unknown API key»: mejor no arrancar
    if (text.chars().anyMatch(Character::isWhitespace)) {
      throw new IllegalStateException(
          "CLOUDINARY_URL tiene espacios, tabuladores o saltos de línea dentro: cópiala de nuevo en"
              + " una sola línea");
    }
    var match = URL.matcher(text);
    if (!match.matches()) {
      throw new IllegalStateException(
          "CLOUDINARY_URL no es válida: tiene que ser cloudinary://<api_key>:<api_secret>@<cloud_name>");
    }
    return new CloudinaryCredentials(
        match.group(1), URLDecoder.decode(match.group(2), StandardCharsets.UTF_8), match.group(3));
  }

  @Override
  public String toString() {
    return "CloudinaryCredentials[apiKey=" + apiKey + ", cloudName=" + cloudName + "]";
  }
}
