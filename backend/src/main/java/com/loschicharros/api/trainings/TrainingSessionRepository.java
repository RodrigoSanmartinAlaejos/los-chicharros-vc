package com.loschicharros.api.trainings;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {

  /** Entrenamientos de un equipo entre dos instantes ({@code to} excluido), por inicio. */
  @Query(
      "SELECT t FROM TrainingSession t JOIN FETCH t.venue LEFT JOIN FETCH t.schedule"
          + " WHERE t.team.id = :teamId AND t.startsAt >= :from AND t.startsAt < :to"
          + " ORDER BY t.startsAt, t.id")
  List<TrainingSession> findByTeamBetween(
      @Param("teamId") Long teamId, @Param("from") Instant from, @Param("to") Instant to);

  /** Inicios de las sesiones que conserva una franja (las que no se rehacen). */
  @Query("SELECT t.startsAt FROM TrainingSession t WHERE t.schedule.id = :scheduleId")
  List<Instant> findStartsBySchedule(@Param("scheduleId") Long scheduleId);

  /** Borra las sesiones de una franja que aún no han empezado y no tienen la lista pasada. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "DELETE FROM TrainingSession t WHERE t.schedule.id = :scheduleId AND t.startsAt > :now"
          + " AND t.attendanceTakenAt IS NULL")
  int deleteFutureOf(@Param("scheduleId") Long scheduleId, @Param("now") Instant now);
}
