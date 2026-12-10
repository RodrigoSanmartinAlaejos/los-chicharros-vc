package com.loschicharros.api.users;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Peticiones de borrado de datos (H37). */
public interface DeletionRequestRepository extends JpaRepository<DeletionRequest, Long> {

  /** La petición pendiente de una cuenta, si la hay (solo puede haber una). */
  Optional<DeletionRequest> findFirstByUserIdAndCompletedAtIsNull(Long userId);

  /** La busca y la bloquea hasta el final de la transacción, para no atenderla dos veces. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM DeletionRequest r WHERE r.id = :id")
  Optional<DeletionRequest> lockById(@Param("id") Long id);

  /** Pendientes, de la que vence antes a la que vence después, con su cuenta y su persona. */
  @Query(
      "SELECT r FROM DeletionRequest r JOIN FETCH r.user u LEFT JOIN FETCH u.person"
          + " WHERE r.completedAt IS NULL ORDER BY r.dueAt, r.id")
  List<DeletionRequest> findPending();

  /** Todas: primero las pendientes por vencimiento y después las atendidas, la última primero. */
  @Query(
      "SELECT r FROM DeletionRequest r JOIN FETCH r.user u LEFT JOIN FETCH u.person"
          + " ORDER BY CASE WHEN r.completedAt IS NULL THEN 0 ELSE 1 END, r.dueAt,"
          + " r.completedAt DESC, r.id")
  List<DeletionRequest> findAllForAdmin();

  /** De esas cuentas, las que tienen una petición pendiente (la lista de usuarios, H26). */
  @Query(
      "SELECT r.user.id FROM DeletionRequest r"
          + " WHERE r.user.id IN :userIds AND r.completedAt IS NULL")
  List<Long> pendingUserIds(@Param("userIds") Collection<Long> userIds);
}
