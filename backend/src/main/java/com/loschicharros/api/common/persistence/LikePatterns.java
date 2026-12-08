package com.loschicharros.api.common.persistence;

/**
 * Patrones para buscar texto con {@code LIKE … ESCAPE '!'} en las consultas: los comodines que
 * escribe el usuario ({@code %} y {@code _}) se buscan tal cual.
 */
public final class LikePatterns {

  private LikePatterns() {}

  /**
   * Patrón que encuentra el texto en cualquier parte. Se quitan los espacios de alrededor; sin
   * texto, encuentra todo.
   *
   * @param text lo que escribe el usuario; puede ser {@code null}
   * @return {@code %texto%} con los comodines escapados con {@code !}
   */
  public static String contains(String text) {
    var stripped = text == null ? "" : text.strip();
    return "%" + stripped.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
  }
}
