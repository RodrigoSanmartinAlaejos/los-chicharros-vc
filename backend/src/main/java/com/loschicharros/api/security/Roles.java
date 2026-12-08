package com.loschicharros.api.security;

/**
 * Nombres de rol para {@code @PreAuthorize}. Los roles de una cuenta están en {@link
 * com.loschicharros.api.users.Role}; hasta H28 todo el panel es solo del administrador.
 */
public final class Roles {

  /** Nombre del rol en la claim {@code roles} del token y en {@code hasRole(...)}. */
  public static final String ADMIN = "ADMIN";

  /** Cualquier cuenta con sesión, tenga el rol que tenga (H29, «Mi cuenta»). */
  public static final String AUTHENTICATED = "isAuthenticated()";

  /** Expresión para {@code @PreAuthorize} de las acciones solo del administrador. */
  public static final String ONLY_ADMIN = "hasRole('" + ADMIN + "')";

  private Roles() {}
}
