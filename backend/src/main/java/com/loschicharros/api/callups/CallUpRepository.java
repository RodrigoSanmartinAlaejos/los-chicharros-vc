package com.loschicharros.api.callups;

import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CallUpRepository extends JpaRepository<CallUp, Long> {

  /** Convocatoria de un partido, con sus personas y equipos. */
  @Query(
      "SELECT c FROM CallUp c JOIN FETCH c.person p JOIN FETCH c.team WHERE c.match.id = :matchId"
          + " ORDER BY p.firstName, p.lastName")
  List<CallUp> findByMatch(@Param("matchId") Long matchId);

  /** Jugadores de un equipo (sin borrar), por dorsal y nombre. */
  @Query(
      "SELECT m FROM TeamMembership m JOIN FETCH m.person p JOIN FETCH m.team"
          + " WHERE m.team.id = :teamId AND m.type = :player AND p.deletedAt IS NULL"
          + " ORDER BY m.shirtNumber NULLS LAST, p.firstName, p.lastName")
  List<TeamMembership> findPlayers(
      @Param("teamId") Long teamId, @Param("player") MembershipType player);

  /**
   * Jugadores de otros equipos del club de la temporada, por nombre o apellidos (la collation de
   * MySQL no distingue mayúsculas ni tildes).
   */
  @Query(
      "SELECT m FROM TeamMembership m JOIN FETCH m.person p JOIN FETCH m.team t"
          + " WHERE t.season.id = :seasonId AND t.ownClub = TRUE AND t.id <> :teamId"
          + " AND m.type = :player AND p.deletedAt IS NULL"
          + " AND p.id NOT IN (SELECT r.person.id FROM TeamMembership r"
          + "   WHERE r.team.id = :teamId AND r.type = :player)"
          + " AND (p.firstName LIKE :pattern ESCAPE '!' OR p.lastName LIKE :pattern ESCAPE '!'"
          + " OR CONCAT(p.firstName, ' ', p.lastName) LIKE :pattern ESCAPE '!')"
          + " ORDER BY p.firstName, p.lastName, t.id")
  List<TeamMembership> searchOtherPlayers(
      @Param("seasonId") Long seasonId,
      @Param("teamId") Long teamId,
      @Param("player") MembershipType player,
      @Param("pattern") String pattern,
      Pageable pageable);

  /** Jugadores de los equipos del club de la temporada que están en la lista. */
  @Query(
      "SELECT m FROM TeamMembership m JOIN FETCH m.person p JOIN FETCH m.team t"
          + " WHERE t.season.id = :seasonId AND t.ownClub = TRUE AND m.type = :player"
          + " AND p.deletedAt IS NULL AND p.id IN :personIds")
  List<TeamMembership> findClubPlayers(
      @Param("seasonId") Long seasonId,
      @Param("player") MembershipType player,
      @Param("personIds") Collection<Long> personIds);

  /** Si el partido se adelanta a antes de la fecha límite, la fecha límite pasa a su inicio. */
  @Modifying(flushAutomatically = true)
  @Query(
      "UPDATE CallUp c SET c.respondBy = :startsAt"
          + " WHERE c.match.id = :matchId AND c.respondBy > :startsAt")
  int clampRespondBy(@Param("matchId") Long matchId, @Param("startsAt") Instant startsAt);

  /** Convocatorias de un partido con un equipo que ya no lo juega. */
  @Modifying(flushAutomatically = true)
  @Query("DELETE FROM CallUp c WHERE c.match.id = :matchId AND c.team.id NOT IN :teamIds")
  int deleteOfOtherTeams(
      @Param("matchId") Long matchId, @Param("teamIds") Collection<Long> teamIds);

  /** Convocatorias de estas personas, de la más próxima a la más lejana (H45). */
  @Query(
      "SELECT c FROM CallUp c JOIN FETCH c.match m JOIN FETCH c.person p JOIN FETCH c.team"
          + " WHERE p.id IN :people ORDER BY m.startsAt, m.id, p.firstName, p.lastName")
  List<CallUp> findOfPeople(@Param("people") Collection<Long> people);

  @Modifying
  @Query("DELETE FROM CallUp c WHERE c.team.id = :teamId")
  int deleteByTeam(@Param("teamId") Long teamId);
}
