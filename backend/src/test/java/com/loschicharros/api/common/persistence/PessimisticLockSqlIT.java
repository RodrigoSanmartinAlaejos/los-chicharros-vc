package com.loschicharros.api.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.loschicharros.api.support.AbstractIntegrationTest;
import com.loschicharros.api.users.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Los bloqueos de fila salen como {@code FOR UPDATE} sin {@code OF <alias>}, que TiDB no entiende
 * (#356): con el dialecto de MySQL, la renovación de la sesión daba 500 en {@code staging} con
 * «Table 'club_staging.rt1_0' doesn't exist». MySQL acepta las dos formas, así que esto no lo vería
 * ningún otro test.
 */
@TestPropertySource(
    properties =
        "spring.jpa.properties.hibernate.session_factory.statement_inspector="
            + "com.loschicharros.api.common.persistence.SqlCapture")
class PessimisticLockSqlIT extends AbstractIntegrationTest {

  @Autowired private EntityManager entityManager;
  @Autowired private TransactionTemplate transactions;

  @BeforeEach
  void clearCapturedSql() {
    SqlCapture.STATEMENTS.clear();
  }

  @Test
  void shouldLockRowsWithoutTheAliasThatTiDbTakesForATable() {
    // Cuando: las dos formas de bloqueo del proyecto, una tabla (el refresh token, la petición de
    // borrado, el token de cuenta) y una consulta con JOIN (los administradores activos, H26)
    transactions.executeWithoutResult(status -> {
      entityManager
          .createQuery("SELECT t FROM RefreshToken t WHERE t.tokenHash = :hash")
          .setParameter("hash", "no-existe")
          .setLockMode(LockModeType.PESSIMISTIC_WRITE)
          .getResultList();
      entityManager
          .createQuery("SELECT u FROM User u JOIN u.roles r WHERE r.role = :role")
          .setParameter("role", Role.ADMIN)
          .setLockMode(LockModeType.PESSIMISTIC_WRITE)
          .getResultList();
    });

    // Entonces: las dos llevan FOR UPDATE, y ninguna con OF
    var locking =
        SqlCapture.STATEMENTS.stream()
            .map(String::toLowerCase)
            .filter(sql -> sql.contains("for update"))
            .toList();
    assertThat(locking).hasSize(2).allSatisfy(sql -> assertThat(sql).doesNotContain(" of "));
  }
}
