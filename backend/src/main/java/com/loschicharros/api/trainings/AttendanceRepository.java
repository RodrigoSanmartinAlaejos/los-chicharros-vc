package com.loschicharros.api.trainings;

import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AttendanceRepository extends JpaRepository<Attendance, Long> {

  /** La lista de un entrenamiento, con sus personas. */
  @Query("SELECT a FROM Attendance a JOIN FETCH a.person WHERE a.session.id = :sessionId")
  List<Attendance> findBySession(@Param("sessionId") Long sessionId);

  /** Jugadores de la plantilla de un equipo (sin borrar), por dorsal y nombre. */
  @Query(
      "SELECT m FROM TeamMembership m JOIN FETCH m.person p"
          + " WHERE m.team.id = :teamId AND m.type = :player AND p.deletedAt IS NULL"
          + " ORDER BY m.shirtNumber NULLS LAST, p.firstName, p.lastName")
  List<TeamMembership> findPlayers(
      @Param("teamId") Long teamId, @Param("player") MembershipType player);
}
