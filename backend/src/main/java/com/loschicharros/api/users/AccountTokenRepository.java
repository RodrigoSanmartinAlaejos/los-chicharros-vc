package com.loschicharros.api.users;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Acceso a los tokens de cuenta. */
public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

  /**
   * Busca un token por su hash y su tipo y lo bloquea hasta el final de la transacción (H23 y H24),
   * para que dos peticiones a la vez con el mismo enlace no lo usen las dos.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<AccountToken> findByTokenHashAndType(String tokenHash, AccountTokenType type);

  /** Anula los tokens de ese tipo de una cuenta que siguen sin usar. */
  @Modifying
  @Query(
      "UPDATE AccountToken t SET t.usedAt = :now"
          + " WHERE t.user.id = :userId AND t.type = :type AND t.usedAt IS NULL")
  int voidUnused(
      @Param("userId") Long userId,
      @Param("type") AccountTokenType type,
      @Param("now") Instant now);

  /** Borra todos los tokens de una cuenta (al atender una petición de borrado, H37). */
  @Modifying
  @Query("DELETE FROM AccountToken t WHERE t.user.id = :userId")
  int deleteAllOfUser(@Param("userId") Long userId);

  /** Tokens de ese tipo sin usar ni caducar de esas cuentas (la lista de usuarios, H22). */
  @Query(
      "SELECT t FROM AccountToken t WHERE t.user.id IN :userIds AND t.type = :type"
          + " AND t.usedAt IS NULL AND t.expiresAt > :now")
  List<AccountToken> findUsable(
      @Param("userIds") Collection<Long> userIds,
      @Param("type") AccountTokenType type,
      @Param("now") Instant now);

  /**
   * Borra como mucho {@code limit} tokens caducados o usados antes de {@code cutoff}, en una
   * transacción propia ({@code TokenCleanup}). {@code DELETE … LIMIT} funciona en MySQL y en TiDB.
   */
  @Transactional
  @Modifying
  @Query(
      value =
          "DELETE FROM account_tokens WHERE expires_at < :cutoff OR used_at < :cutoff LIMIT :limit",
      nativeQuery = true)
  int deleteUnusableBefore(@Param("cutoff") Instant cutoff, @Param("limit") int limit);
}
