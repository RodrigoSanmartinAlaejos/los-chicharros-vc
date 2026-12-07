package com.loschicharros.api.users;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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

  /** Cuentas sin borrar, con su persona (la lista del panel, H22). */
  @EntityGraph(attributePaths = "person")
  Page<User> findByDeletedAtIsNull(Pageable pageable);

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
