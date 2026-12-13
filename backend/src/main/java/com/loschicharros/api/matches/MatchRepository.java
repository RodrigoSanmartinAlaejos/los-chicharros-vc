package com.loschicharros.api.matches;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MatchRepository extends JpaRepository<Match, Long> {

  /**
   * Partidos con los filtros que lleguen (cualquiera puede ser {@code null}, salvo {@code
   * statuses}, que lleva los estados que valen); {@code to} excluido. Con {@code ownClub}, los que
   * tienen algún equipo del club ({@code true}) o ninguno ({@code false}).
   */
  @EntityGraph(attributePaths = {"matchday", "homeTeam.category", "awayTeam.category", "venue"})
  @Query(
      "SELECT m FROM Match m WHERE (:teamId IS NULL OR m.homeTeam.id = :teamId"
          + " OR m.awayTeam.id = :teamId)"
          + " AND (:venueId IS NULL OR m.venue.id = :venueId)"
          + " AND (:from IS NULL OR m.startsAt >= :from)"
          + " AND (:to IS NULL OR m.startsAt < :to)"
          + " AND m.status IN :statuses"
          + " AND (:ownClub IS NULL OR (CASE WHEN m.homeTeam.ownClub = true"
          + " OR m.awayTeam.ownClub = true THEN true ELSE false END) = :ownClub)")
  Page<Match> search(
      @Param("teamId") Long teamId,
      @Param("venueId") Long venueId,
      @Param("from") Instant from,
      @Param("to") Instant to,
      @Param("statuses") Collection<MatchStatus> statuses,
      @Param("ownClub") Boolean ownClub,
      Pageable pageable);

  /** Partidos de unas jornadas, por fecha y hora. */
  @EntityGraph(attributePaths = {"matchday", "homeTeam.category", "awayTeam.category", "venue"})
  @Query("SELECT m FROM Match m WHERE m.matchday.id IN :matchdayIds ORDER BY m.startsAt, m.id")
  List<Match> findByMatchdays(@Param("matchdayIds") Collection<Long> matchdayIds);

  /** Si alguno de los equipos ya juega en la jornada, sin contar el partido {@code excludedId}. */
  @Query(
      "SELECT m FROM Match m WHERE m.matchday.id = :matchdayId AND m.id <> :excludedId"
          + " AND (m.homeTeam.id IN :teamIds OR m.awayTeam.id IN :teamIds)")
  List<Match> findInMatchday(
      @Param("matchdayId") Long matchdayId,
      @Param("teamIds") Collection<Long> teamIds,
      @Param("excludedId") Long excludedId);
}
