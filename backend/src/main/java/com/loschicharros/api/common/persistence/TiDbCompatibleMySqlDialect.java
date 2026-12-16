package com.loschicharros.api.common.persistence;

import org.hibernate.dialect.MySQLDialect;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;

/**
 * El dialecto de MySQL, pero con {@code FOR UPDATE} sin {@code OF <alias>} (#356).
 *
 * <p>Con MySQL 8, Hibernate bloquea las filas de una consulta con {@code @Lock(PESSIMISTIC_WRITE)}
 * escribiendo {@code ... FOR UPDATE OF rt1_0}. MySQL lo entiende, pero TiDB toma el alias por una
 * tabla y falla con «Table 'club_staging.rt1_0' doesn't exist» (error 1146): en {@code staging} y
 * {@code prod} fallaban así la renovación de la sesión, aceptar una invitación o recuperar la
 * contraseña, quitar el rol de administrador y atender una petición de borrado. Sin el alias, el
 * {@code FOR UPDATE} bloquea las filas de todas las tablas de la consulta, que en MySQL y en TiDB
 * es lo que se quiere aquí. Se usa en todos los entornos, también en los tests con MySQL, para que
 * prueben el mismo SQL que llega a TiDB. Es lo mismo que hace {@code TiDBDialect} de
 * hibernate-community-dialects, sin traer ese módulo ni el resto de sus diferencias.
 */
public class TiDbCompatibleMySqlDialect extends MySQLDialect {

  public TiDbCompatibleMySqlDialect() {
    super();
  }

  public TiDbCompatibleMySqlDialect(DialectResolutionInfo info) {
    super(info);
  }

  @Override
  protected boolean supportsAliasLocks() {
    return false;
  }
}
