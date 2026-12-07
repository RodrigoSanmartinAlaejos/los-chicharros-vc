package com.loschicharros.api.users;

import java.time.Duration;

/** Para qué sirve un token de cuenta y cuánto dura (diccionario de datos de la fase 2). */
public enum AccountTokenType {
  /** Invitación a crear la contraseña (H22, H23): 7 días. */
  INVITATION(Duration.ofDays(7)),
  /** Recuperación de la contraseña (H24): 1 hora. */
  PASSWORD_RESET(Duration.ofHours(1));

  private final Duration validity;

  AccountTokenType(Duration validity) {
    this.validity = validity;
  }

  public Duration validity() {
    return validity;
  }
}
