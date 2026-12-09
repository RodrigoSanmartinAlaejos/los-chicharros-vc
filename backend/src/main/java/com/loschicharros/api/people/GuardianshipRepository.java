package com.loschicharros.api.people;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface GuardianshipRepository extends JpaRepository<Guardianship, Long> {

  /** Tutores sin borrar del menor, con su persona, en el orden en que se registraron. */
  @Query(
      "SELECT g FROM Guardianship g JOIN FETCH g.guardian p"
          + " WHERE g.minor.id = :minorId AND p.deletedAt IS NULL ORDER BY g.id")
  List<Guardianship> findActiveOfMinor(@Param("minorId") Long minorId);

  /** Tutores sin borrar de esos menores, en el orden en que se registraron (H33). */
  @Query(
      "SELECT g FROM Guardianship g JOIN FETCH g.guardian p"
          + " WHERE g.minor.id IN :minorIds AND p.deletedAt IS NULL ORDER BY g.id")
  List<Guardianship> findActiveOfMinors(@Param("minorIds") Collection<Long> minorIds);

  /** Todas las tutelas del menor, también las de tutores borrados. */
  List<Guardianship> findByMinorId(Long minorId);

  Optional<Guardianship> findByIdAndMinorId(Long id, Long minorId);

  boolean existsByGuardianIdAndMinorId(Long guardianId, Long minorId);

  /**
   * Si la persona es tutora de algún menor sin borrar: entonces su cuenta lleva {@code GUARDIAN}.
   */
  @Query(
      "SELECT COUNT(g) > 0 FROM Guardianship g"
          + " WHERE g.guardian.id = :guardianId AND g.minor.deletedAt IS NULL")
  boolean isGuardianOfSomeone(@Param("guardianId") Long guardianId);
}
