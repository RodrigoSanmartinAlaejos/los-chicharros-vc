package com.loschicharros.api.trainings;

import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;
import com.loschicharros.api.trainings.dto.AttendanceRate;
import com.loschicharros.api.trainings.dto.ExportedAttendance;
import com.loschicharros.api.trainings.dto.MyAttendance;
import com.loschicharros.api.trainings.dto.MyTraining;
import com.loschicharros.api.trainings.dto.TrainingSessionResponse;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mis próximos entrenamientos y mi asistencia, y los de mis menores (H51). Solo como jugador o
 * tutor: los equipos que entreno se ven en su pestaña (decisión del usuario al empezar el sprint
 * 22). La asistencia se calcula como en H50 y nunca es la de otros (RNF-49).
 */
@Service
@Transactional(readOnly = true)
public class MyTrainingService {

  static final int DEFAULT_LIMIT = 10;
  static final int MAX_LIMIT = 50;

  private final UserRepository users;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  MyTrainingService(UserRepository users, EntityManager entityManager) {
    this(users, entityManager, Clock.systemUTC());
  }

  MyTrainingService(UserRepository users, EntityManager entityManager, Clock clock) {
    this.users = users;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * Los entrenamientos desde hoy (hora de Canarias) de los equipos en los que juego yo o mis
   * menores, por fecha; los cancelados también, marcados.
   *
   * @throws InvalidFieldException si {@code limit} no está entre 1 y 50
   */
  public List<MyTraining> trainings(long userId, Integer limit) {
    var max = limit == null ? DEFAULT_LIMIT : limit;
    if (max < 1 || max > MAX_LIMIT) {
      throw new InvalidFieldException("limit", "Entre 1 y " + MAX_LIMIT);
    }
    var me = personOf(userId);
    if (me == null) {
      return List.of();
    }
    var rows =
        entityManager
            .createQuery(
                "SELECT s, m.person FROM TrainingSession s JOIN FETCH s.venue JOIN FETCH s.team,"
                    + " TeamMembership m WHERE m.team = s.team AND m.type = :player"
                    + " AND m.person.id IN :people AND s.startsAt >= :from"
                    + " ORDER BY s.startsAt, s.id, m.person.firstName",
                Object[].class)
            .setParameter("player", MembershipType.PLAYER)
            .setParameter("people", people(me))
            .setParameter("from", ClubTime.startOf(ClubTime.dayOf(clock.instant())))
            .getResultList();
    var bySession = new LinkedHashMap<TrainingSession, List<Person>>();
    for (var row : rows) {
      var session = (TrainingSession) row[0];
      if (!bySession.containsKey(session) && bySession.size() == max) {
        break;
      }
      bySession.computeIfAbsent(session, key -> new ArrayList<>()).add((Person) row[1]);
    }
    return bySession.entrySet().stream()
        .map(entry ->
            new MyTraining(
                TrainingSessionResponse.from(entry.getKey()),
                TeamSummary.from(entry.getKey().getTeam()),
                entry.getValue().stream().map(PublicPerson::from).toList()))
        .toList();
  }

  /**
   * Mi asistencia y la de mis menores en cada equipo de la temporada activa en el que juegan: la
   * mía primero y luego la de cada menor, por nombre y equipo.
   */
  public List<MyAttendance> attendance(long userId) {
    var me = personOf(userId);
    if (me == null) {
      return List.of();
    }
    var people = people(me);
    var memberships =
        entityManager
            .createQuery(
                "SELECT m FROM TeamMembership m JOIN FETCH m.person JOIN FETCH m.team t"
                    + " WHERE m.type = :player AND m.person.id IN :people AND t.season.active = TRUE",
                TeamMembership.class)
            .setParameter("player", MembershipType.PLAYER)
            .setParameter("people", people)
            .getResultList();
    var tallies =
        entityManager
            .createQuery(
                "SELECT a.person.id, a.session.team.id, COUNT(a),"
                    + " SUM(CASE WHEN a.present = TRUE THEN 1 ELSE 0 END)"
                    + " FROM Attendance a WHERE a.person.id IN :people"
                    + " AND a.session.cancelled = FALSE GROUP BY a.person.id, a.session.team.id",
                Object[].class)
            .setParameter("people", people)
            .getResultList();
    return memberships.stream()
        .map(membership -> {
          var person = membership.getPerson();
          var team = membership.getTeam();
          var tally =
              tallies.stream()
                  .filter(row ->
                      Objects.equals(row[0], person.getId())
                          && Objects.equals(row[1], team.getId()))
                  .findFirst();
          var counted = tally.map(row -> ((Number) row[2]).longValue()).orElse(0L);
          var attended = tally.map(row -> ((Number) row[3]).longValue()).orElse(0L);
          return new MyAttendance(
              PublicPerson.from(person),
              Objects.equals(person.getId(), me),
              TeamSummary.from(team),
              AttendanceRate.of(counted, attended));
        })
        .sorted(
            Comparator.comparing((MyAttendance one) -> !one.mine())
                .thenComparing(one -> one.person().displayName())
                .thenComparing(one -> one.team().name()))
        .toList();
  }

  /**
   * Toda mi asistencia y la de mis menores, una fila por entrenamiento con la lista pasada, de
   * todas las temporadas y del más reciente al más antiguo, para la exportación de mis datos (T22,
   * RNF-20). Con el motivo de cada ausencia; nunca la de otros (RNF-49).
   */
  public List<ExportedAttendance> export(long userId) {
    var me = personOf(userId);
    if (me == null) {
      return List.of();
    }
    return entityManager
        .createQuery(
            "SELECT a FROM Attendance a JOIN FETCH a.person p JOIN FETCH a.session s"
                + " JOIN FETCH s.team t JOIN FETCH t.category JOIN FETCH t.season"
                + " WHERE p.id IN :people ORDER BY s.startsAt DESC, p.firstName, p.lastName",
            Attendance.class)
        .setParameter("people", people(me))
        .getResultList()
        .stream()
        .map(ExportedAttendance::from)
        .toList();
  }

  /** Mi persona y los menores sin borrar de los que soy tutor. */
  private List<Long> people(Long me) {
    var people = new ArrayList<Long>();
    people.add(me);
    people.addAll(
        entityManager
            .createQuery(
                "SELECT g.minor.id FROM Guardianship g"
                    + " WHERE g.guardian.id = :me AND g.minor.deletedAt IS NULL",
                Long.class)
            .setParameter("me", me)
            .getResultList());
    return people;
  }

  /** La persona de la cuenta, o {@code null} si no tiene (el administrador inicial). */
  private Long personOf(long userId) {
    return users.findById(userId).map(User::getPerson).map(Person::getId).orElse(null);
  }
}
