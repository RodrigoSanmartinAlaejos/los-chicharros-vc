package com.loschicharros.api.me;

import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.matches.Match;
import com.loschicharros.api.matches.MatchStatus;
import com.loschicharros.api.matches.dto.MatchResponse;
import com.loschicharros.api.me.dto.MyMatch;
import com.loschicharros.api.me.dto.MyTeam;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mis equipos y mis próximos partidos (H30, inicio de «Mi área»): los de mi persona y los de los
 * menores a mi cargo (H31), siempre de la temporada activa. Una cuenta sin persona, como la del
 * administrador inicial, no tiene ninguno.
 */
@Service
@Transactional(readOnly = true)
public class MyClubService {

  /** Partidos que aún se van a jugar: los programados y los aplazados. */
  private static final Set<MatchStatus> UPCOMING =
      Set.of(MatchStatus.SCHEDULED, MatchStatus.POSTPONED);

  private final UserRepository users;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  public MyClubService(UserRepository users, EntityManager entityManager) {
    this(users, entityManager, Clock.systemUTC());
  }

  MyClubService(UserRepository users, EntityManager entityManager, Clock clock) {
    this.users = users;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * Mis equipos y los de mis menores en la temporada activa: primero los míos y después los de cada
   * menor, por categoría.
   *
   * @param userId cuenta de la sesión
   * @return una entrada por pertenencia; vacía si la cuenta no tiene persona
   */
  public List<MyTeam> teams(long userId) {
    var personId = personOf(userId);
    if (personId == null) {
      return List.of();
    }
    return memberships(personId).stream()
        .map(m -> MyTeam.from(m, m.getPerson().getId().equals(personId)))
        .toList();
  }

  /**
   * Los próximos partidos de mis equipos y los de mis menores: programados o aplazados, desde hoy
   * (hora de Canarias) y por fecha. Un partido sale una sola vez, aunque jueguen dos de los míos.
   *
   * @param userId cuenta de la sesión
   * @param limit cuántos como mucho
   * @return los partidos, con quién juega o entrena en cada uno; vacía si la cuenta no tiene
   *     persona
   */
  public List<MyMatch> matches(long userId, int limit) {
    var personId = personOf(userId);
    if (personId == null) {
      return List.of();
    }
    var memberships = memberships(personId);
    if (memberships.isEmpty()) {
      return List.of();
    }
    var teamIds = memberships.stream().map(m -> m.getTeam().getId()).distinct().toList();
    var from = LocalDate.now(clock.withZone(ClubTime.ZONE)).atStartOfDay(ClubTime.ZONE).toInstant();
    var matches =
        entityManager
            .createQuery(
                "SELECT m FROM Match m JOIN FETCH m.matchday d JOIN FETCH d.competition"
                    + " JOIN FETCH m.homeTeam h JOIN FETCH h.category"
                    + " JOIN FETCH m.awayTeam a JOIN FETCH a.category LEFT JOIN FETCH m.venue"
                    + " WHERE (h.id IN :teamIds OR a.id IN :teamIds)"
                    + " AND m.status IN :statuses AND m.startsAt >= :from"
                    + " ORDER BY m.startsAt, m.id",
                Match.class)
            .setParameter("teamIds", teamIds)
            .setParameter("statuses", UPCOMING)
            .setParameter("from", from)
            .setMaxResults(limit)
            .getResultList();
    return matches.stream()
        .map(match -> new MyMatch(MatchResponse.from(match), people(match, memberships)))
        .toList();
  }

  /** Quién de los míos está en alguno de los dos equipos del partido, sin repetir a nadie. */
  private static List<PublicPerson> people(Match match, List<TeamMembership> memberships) {
    var teams = Set.of(match.getHomeTeam().getId(), match.getAwayTeam().getId());
    var people = new LinkedHashMap<Long, PublicPerson>();
    memberships.stream()
        .filter(m -> teams.contains(m.getTeam().getId()))
        .forEach(m -> people.putIfAbsent(m.getPerson().getId(), PublicPerson.from(m.getPerson())));
    return new ArrayList<>(people.values());
  }

  /**
   * Pertenencias de la temporada activa de mi persona y de mis menores sin borrar: primero las
   * mías, después las de cada menor por nombre y, dentro de cada persona, por categoría.
   */
  private List<TeamMembership> memberships(Long personId) {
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
                    + " JOIN FETCH t.category JOIN t.season s"
                    + " WHERE p.id IN :people AND p.deletedAt IS NULL AND s.active = TRUE",
                TeamMembership.class)
            .setParameter("people", people)
            .getResultList();
    Comparator<TeamMembership> order =
        Comparator.<TeamMembership, Boolean>comparing(
                m -> !Objects.equals(m.getPerson().getId(), personId))
            .thenComparing(m -> m.getPerson().getFirstName())
            .thenComparing(m -> m.getPerson().getLastName())
            .thenComparingInt(m -> m.getTeam().getCategory().getSortOrder())
            .thenComparing(m -> m.getTeam().getId());
    return found.stream().sorted(order).toList();
  }

  /** La persona de la cuenta, o {@code null} si no tiene (el administrador inicial). */
  private Long personOf(long userId) {
    return users.findById(userId).map(User::getPerson).map(person -> person.getId()).orElse(null);
  }
}
