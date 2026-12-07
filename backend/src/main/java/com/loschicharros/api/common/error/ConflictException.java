package com.loschicharros.api.common.error;

/**
 * La petición choca con el estado actual de los datos (por ejemplo, borrar una categoría que tiene
 * equipos): se traduce a 409. El mensaje se muestra al usuario, así que va en español y sin datos
 * internos.
 */
public class ConflictException extends RuntimeException {

  private final String field;

  public ConflictException(String message) {
    this(null, message);
  }

  /**
   * Conflicto de un campo concreto (por ejemplo, un email que ya usa otra cuenta): el 409 lleva
   * {@code errors} con ese campo, para que el formulario lo muestre a su lado.
   */
  public ConflictException(String field, String message) {
    super(message);
    this.field = field;
  }

  /** El campo del conflicto, o {@code null} si no es de un campo. */
  public String getField() {
    return field;
  }
}
