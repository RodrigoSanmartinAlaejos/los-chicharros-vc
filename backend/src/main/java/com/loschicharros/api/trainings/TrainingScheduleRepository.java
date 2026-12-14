package com.loschicharros.api.trainings;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface TrainingScheduleRepository extends JpaRepository<TrainingSchedule, Long> {

  /** El horario de un equipo, por día y hora. */
  @Query(
      "SELECT s FROM TrainingSchedule s JOIN FETCH s.venue WHERE s.team.id = :teamId"
          + " ORDER BY s.dayOfWeek, s.startTime, s.id")
  List<TrainingSchedule> findByTeam(@Param("teamId") Long teamId);
}
