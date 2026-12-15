package com.loschicharros.api.trainings;

import com.loschicharros.api.callups.CallUpResponseValue;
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

  /**
   * Asistencia por persona en los entrenamientos no cancelados de un equipo (H50). Solo hay filas
   * en los que tienen la lista pasada.
   */
  @Query(
      "SELECT new com.loschicharros.api.trainings.AttendanceTally(a.person.id, COUNT(a),"
          + " SUM(CASE WHEN a.present = TRUE THEN 1 ELSE 0 END))"
          + " FROM Attendance a WHERE a.session.team.id = :teamId AND a.session.cancelled = FALSE"
          + " GROUP BY a.person.id")
  List<AttendanceTally> attendanceByPerson(@Param("teamId") Long teamId);

  /** Entrenamientos no cancelados de un equipo con lista pasada (H50). */
  @Query(
      "SELECT COUNT(s) FROM TrainingSession s WHERE s.team.id = :teamId AND s.cancelled = FALSE"
          + " AND s.attendanceTakenAt IS NOT NULL")
  long countTakenSessions(@Param("teamId") Long teamId);

  /** Convocatorias por persona con un equipo y cuántas respondió «asisto» (H50). */
  @Query(
      "SELECT new com.loschicharros.api.trainings.AttendanceTally(c.person.id, COUNT(c),"
          + " SUM(CASE WHEN c.response = :attending THEN 1 ELSE 0 END))"
          + " FROM CallUp c WHERE c.team.id = :teamId GROUP BY c.person.id")
  List<AttendanceTally> callUpsByPerson(
      @Param("teamId") Long teamId, @Param("attending") CallUpResponseValue attending);
}
