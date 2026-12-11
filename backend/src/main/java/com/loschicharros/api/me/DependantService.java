package com.loschicharros.api.me;

import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.me.dto.Dependant;
import com.loschicharros.api.me.dto.DependantTeam;
import com.loschicharros.api.me.dto.DependantUpdateRequest;
import com.loschicharros.api.people.Guardianship;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mis menores (H32): el tutor ve los datos y los equipos de los menores a su cargo y cambia su
 * teléfono de contacto y su consentimiento de imagen. No basta con el rol {@code GUARDIAN}: el
 * menor tiene que estar entre las tutelas de la persona de la cuenta. Un menor que no es mío da
 * 404, aunque exista, para no revelarlo (RNF-40).
 */
@Service
@Transactional(readOnly = true)
public class DependantService {

  private static final String RESOURCE = "persona";

  private final UserRepository users;
  private final EntityManager entityManager;

  DependantService(UserRepository users, EntityManager entityManager) {
    this.users = users;
    this.entityManager = entityManager;
  }

  /**
   * Los menores sin borrar de los que soy tutor, por nombre, con sus equipos de la temporada
   * activa.
   *
   * @param userId cuenta de la sesión
   * @return mis menores; vacía si la cuenta no tiene persona
   */
  public List<Dependant> findMine(long userId) {
    var guardianships = guardianshipsOf(userId, null);
    var teams = teamsOf(guardianships.stream().map(g -> g.getMinor().getId()).toList());
    return guardianships.stream()
        .map(g ->
            Dependant.from(
                g.getMinor(),
                g.getRelationship(),
                teams.getOrDefault(g.getMinor().getId(), List.of())))
        .toList();
  }

  /**
   * Cambia el teléfono de contacto y el consentimiento de imagen de un menor a mi cargo. Sin
   * consentimiento, la web pública deja de dar su foto desde ese momento.
   *
   * @param userId cuenta de la sesión
   * @param minorId menor
   * @param request teléfono y consentimiento
   * @return el menor con los datos nuevos
   * @throws ResourceNotFoundException si el menor no existe, está borrado o no es mío
   */
  @Transactional
  public Dependant update(long userId, long minorId, DependantUpdateRequest request) {
    var guardianship =
        guardianshipsOf(userId, minorId).stream()
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, minorId));
    var minor = guardianship.getMinor();
    minor.changeContact(request.phone(), request.imageConsent());
    entityManager.flush();
    return Dependant.from(
        minor,
        guardianship.getRelationship(),
        teamsOf(List.of(minorId)).getOrDefault(minorId, List.of()));
  }

  /** Mis tutelas de menores sin borrar; con {@code minorId}, solo la de ese menor. */
  private List<Guardianship> guardianshipsOf(long userId, Long minorId) {
    var personId =
        users.findById(userId).map(User::getPerson).map(person -> person.getId()).orElse(null);
    if (personId == null) {
      return List.of();
    }
    return entityManager
        .createQuery(
            "SELECT g FROM Guardianship g JOIN FETCH g.minor m"
                + " WHERE g.guardian.id = :personId AND m.deletedAt IS NULL"
                + " AND (:minorId IS NULL OR m.id = :minorId)"
                + " ORDER BY m.firstName, m.lastName, m.id",
            Guardianship.class)
        .setParameter("personId", personId)
        .setParameter("minorId", minorId)
        .getResultList();
  }

  /** Equipos de la temporada activa de cada menor, por categoría, con sus entrenadores. */
  private Map<Long, List<DependantTeam>> teamsOf(Collection<Long> minorIds) {
    if (minorIds.isEmpty()) {
      return Map.of();
    }
    var memberships =
        entityManager
            .createQuery(
                "SELECT m FROM TeamMembership m JOIN FETCH m.team t JOIN FETCH t.category c"
                    + " JOIN t.season s WHERE m.person.id IN :minorIds AND s.active = TRUE"
                    + " ORDER BY c.sortOrder, t.id",
                TeamMembership.class)
            .setParameter("minorIds", minorIds)
            .getResultList();
    var coaches = coachesOf(memberships.stream().map(m -> m.getTeam().getId()).distinct().toList());
    return memberships.stream()
        .collect(
            Collectors.groupingBy(
                m -> m.getPerson().getId(),
                Collectors.mapping(
                    m ->
                        DependantTeam.from(m, coaches.getOrDefault(m.getTeam().getId(), List.of())),
                    Collectors.toList())));
  }

  /** Entrenadores sin borrar de cada equipo, por nombre. */
  private Map<Long, List<PublicPerson>> coachesOf(Collection<Long> teamIds) {
    if (teamIds.isEmpty()) {
      return Map.of();
    }
    return entityManager
        .createQuery(
            "SELECT m FROM TeamMembership m JOIN FETCH m.person p"
                + " WHERE m.team.id IN :teamIds AND m.type = :coach AND p.deletedAt IS NULL",
            TeamMembership.class)
        .setParameter("teamIds", teamIds)
        .setParameter("coach", MembershipType.COACH)
        .getResultList()
        .stream()
        .sorted(
            Comparator.comparing((TeamMembership m) -> m.getPerson().getFirstName())
                .thenComparing(m -> m.getPerson().getLastName()))
        .collect(
            Collectors.groupingBy(
                m -> m.getTeam().getId(),
                Collectors.mapping(m -> PublicPerson.from(m.getPerson()), Collectors.toList())));
  }
}
