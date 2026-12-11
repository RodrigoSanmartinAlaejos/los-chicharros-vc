package com.loschicharros.api.users;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso a las cuentas. */
public interface UserRepository extends JpaRepository<User, Long> {

  /** Busca una cuenta por email ya normalizado (ver {@link User#normalizeEmail}). */
  Optional<User> findByEmail(String email);

  /** Si alguna cuenta usa ya ese email, normalizado. */
  boolean existsByEmail(String email);

  /** Si la persona ya tiene cuenta. */
  boolean existsByPersonId(Long personId);

  /** La cuenta sin borrar de una persona, si tiene (los tutores, H31). */
  Optional<User> findByPersonIdAndDeletedAtIsNull(Long personId);

  /** De esas personas, las que tienen cuenta sin borrar. */
  @Query("SELECT u.person.id FROM User u WHERE u.person.id IN :personIds AND u.deletedAt IS NULL")
  Set<Long> personIdsWithAccount(@Param("personIds") Collection<Long> personIds);

  /** Cuentas sin borrar, con su persona (la lista del panel, H22). */
  @EntityGraph(attributePaths = "person")
  Page<User> findByDeletedAtIsNull(Pageable pageable);

  /**
   * Cuentas sin borrar cuyo email, o el nombre, los apellidos o el nombre completo de su persona,
   * contienen el patrón, y que tienen ese rol si se pide (H26). La colación {@code ai_ci} no
   * distingue mayúsculas ni tildes.
   *
   * @param pattern patrón de {@code LIKE} con {@code !} como escape
   * @param role rol que deben tener, o {@code null} para todos
   */
  @EntityGraph(attributePaths = "person")
  @Query(
      value =
          "SELECT u FROM User u LEFT JOIN u.person p WHERE u.deletedAt IS NULL"
              + " AND (:role IS NULL OR EXISTS"
              + " (SELECT 1 FROM UserRole r WHERE r.user = u AND r.role = :role))"
              + " AND (u.email LIKE :pattern ESCAPE '!'"
              + " OR p.firstName LIKE :pattern ESCAPE '!'"
              + " OR p.lastName LIKE :pattern ESCAPE '!'"
              + " OR CONCAT(p.firstName, ' ', p.lastName) LIKE :pattern ESCAPE '!')",
      countQuery =
          "SELECT COUNT(u) FROM User u LEFT JOIN u.person p WHERE u.deletedAt IS NULL"
              + " AND (:role IS NULL OR EXISTS"
              + " (SELECT 1 FROM UserRole r WHERE r.user = u AND r.role = :role))"
              + " AND (u.email LIKE :pattern ESCAPE '!'"
              + " OR p.firstName LIKE :pattern ESCAPE '!'"
              + " OR p.lastName LIKE :pattern ESCAPE '!'"
              + " OR CONCAT(p.firstName, ' ', p.lastName) LIKE :pattern ESCAPE '!')")
  Page<User> search(@Param("pattern") String pattern, @Param("role") Role role, Pageable pageable);

  /**
   * Ids de las cuentas activas y sin borrar con ese rol, bloqueadas hasta el final de la
   * transacción: dos administradores que se quitan el rol a la vez no pueden dejar el club sin
   * ninguno (H26).
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "SELECT u FROM User u JOIN u.roles r"
          + " WHERE r.role = :role AND u.active = TRUE AND u.deletedAt IS NULL")
  List<User> lockActiveWithRole(@Param("role") Role role);

  /** Una cuenta sin borrar. */
  Optional<User> findByIdAndDeletedAtIsNull(Long id);

  /** Cuentas cuyo email termina así (los usuarios de demo, T18). */
  List<User> findByEmailEndingWith(String suffix);

  /** Si hay alguna cuenta activa y sin borrar con ese rol. */
  @Query(
      "SELECT COUNT(u) > 0 FROM User u JOIN u.roles r"
          + " WHERE r.role = :role AND u.active = TRUE AND u.deletedAt IS NULL")
  boolean existsActiveWithRole(@Param("role") Role role);
}
