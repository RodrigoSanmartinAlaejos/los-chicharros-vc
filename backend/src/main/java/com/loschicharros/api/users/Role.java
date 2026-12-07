package com.loschicharros.api.users;

import java.util.EnumSet;
import java.util.Set;

/**
 * Roles de una cuenta (matriz de permisos y columna {@code user_roles.role}). Una cuenta puede
 * tener varios. En el token y en {@code hasRole(...)} van con este mismo nombre.
 */
public enum Role {
  MEMBER,
  GUARDIAN,
  COACH,
  COORDINATOR,
  COMMUNICATIONS,
  TREASURER,
  ADMIN;

  /** Roles que entran al panel de gestión; los demás llegan a «Mi área» (H27). */
  public static final Set<Role> MANAGEMENT =
      EnumSet.of(ADMIN, COORDINATOR, COMMUNICATIONS, TREASURER);
}
