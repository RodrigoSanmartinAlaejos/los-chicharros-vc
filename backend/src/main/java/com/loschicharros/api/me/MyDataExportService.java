package com.loschicharros.api.me;

import com.loschicharros.api.callups.MyCallUpService;
import com.loschicharros.api.common.error.UnauthorizedException;
import com.loschicharros.api.me.dto.ExportedMembership;
import com.loschicharros.api.me.dto.MyDataExport;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.trainings.MyTrainingService;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exportar mis datos (H36, RNF-20, derecho de acceso): mi cuenta y mi persona, mis pertenencias y
 * las de mis menores de todas las temporadas, mis menores, los avisos que me llegan y, desde la
 * fase 3 (T22), las convocatorias y la asistencia mías y de mis menores. Nunca la contraseña, los
 * tokens ni los datos privados de otras personas.
 */
@Service
@Transactional(readOnly = true)
public class MyDataExportService {

  private final UserRepository users;
  private final MeService me;
  private final DependantService dependants;
  private final MyAnnouncementsService announcements;
  private final MyCallUpService callUps;
  private final MyTrainingService trainings;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  MyDataExportService(
      UserRepository users,
      MeService me,
      DependantService dependants,
      MyAnnouncementsService announcements,
      MyCallUpService callUps,
      MyTrainingService trainings,
      EntityManager entityManager) {
    this(
        users, me, dependants, announcements, callUps, trainings, entityManager, Clock.systemUTC());
  }

  MyDataExportService(
      UserRepository users,
      MeService me,
      DependantService dependants,
      MyAnnouncementsService announcements,
      MyCallUpService callUps,
      MyTrainingService trainings,
      EntityManager entityManager,
      Clock clock) {
    this.users = users;
    this.me = me;
    this.dependants = dependants;
    this.announcements = announcements;
    this.callUps = callUps;
    this.trainings = trainings;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * Todo lo que el club guarda de mí y de mis menores.
   *
   * @param userId cuenta de la sesión
   * @return los datos; una cuenta sin persona solo tiene la cuenta y los avisos al club
   * @throws UnauthorizedException si la cuenta ya no existe o no puede entrar
   */
  public MyDataExport export(long userId) {
    var account = me.get(userId);
    var personId =
        users.findById(userId).map(User::getPerson).map(person -> person.getId()).orElse(null);
    return new MyDataExport(
        Instant.now(clock).truncatedTo(ChronoUnit.SECONDS),
        account,
        personId == null ? List.of() : memberships(personId),
        dependants.findMine(userId),
        announcements.mine(userId, PageRequest.of(0, Integer.MAX_VALUE)).content(),
        callUps.mine(userId, "all"),
        trainings.export(userId));
  }

  /**
   * Pertenencias de mi persona y de mis menores sin borrar, de todas las temporadas: de la
   * temporada más reciente a la más antigua y, dentro de cada una, primero las mías y después las
   * de cada menor, por categoría.
   */
  private List<ExportedMembership> memberships(Long personId) {
    var people = new ArrayList<Long>();
    people.add(personId);
    people.addAll(
        entityManager
            .createQuery(
                "SELECT g.minor.id FROM Guardianship g"
                    + " WHERE g.guardian.id = :personId AND g.minor.deletedAt IS NULL",
                Long.class)
            .setParameter("personId", personId)
            .getResultList());
    var found =
        entityManager
            .createQuery(
                "SELECT m FROM TeamMembership m JOIN FETCH m.person p JOIN FETCH m.team t"
                    + " JOIN FETCH t.category JOIN FETCH t.season"
                    + " WHERE p.id IN :people AND p.deletedAt IS NULL",
                TeamMembership.class)
            .setParameter("people", people)
            .getResultList();
    Comparator<TeamMembership> order =
        Comparator.<TeamMembership, LocalDate>comparing(
                m -> m.getTeam().getSeason().getStartDate(), Comparator.reverseOrder())
            .thenComparing(m -> !Objects.equals(m.getPerson().getId(), personId))
            .thenComparing(m -> m.getPerson().getFirstName())
            .thenComparing(m -> m.getPerson().getLastName())
            .thenComparingInt(m -> m.getTeam().getCategory().getSortOrder())
            .thenComparing(m -> m.getTeam().getId());
    return found.stream()
        .sorted(order)
        .map(m -> ExportedMembership.from(m, m.getPerson().getId().equals(personId)))
        .toList();
  }
}
