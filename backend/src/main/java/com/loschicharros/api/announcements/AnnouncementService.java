package com.loschicharros.api.announcements;

import static com.loschicharros.api.security.Roles.ADMIN;
import static com.loschicharros.api.security.Roles.COMMUNICATIONS;
import static com.loschicharros.api.security.Roles.COORDINATOR;
import static com.loschicharros.api.security.Roles.TREASURER;

import com.loschicharros.api.announcements.dto.AnnouncementRecipient;
import com.loschicharros.api.announcements.dto.AnnouncementRequest;
import com.loschicharros.api.announcements.dto.AnnouncementResponse;
import com.loschicharros.api.common.audit.CurrentUser;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.persistence.LikePatterns;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.Coaching;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.teams.TeamDeletingEvent;
import com.loschicharros.api.users.User;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Avisos que se publican (H34). Quién puede a qué destinatario, según la matriz de permisos:
 *
 * <ul>
 *   <li>al club: coordinación, comunicación y administración;
 *   <li>a un equipo: coordinación, administración y el entrenador de ese equipo;
 *   <li>a una persona: coordinación, tesorería, administración y el entrenador de un equipo de esa
 *       persona.
 * </ul>
 *
 * <p>Quien publica con un rol del panel firma con su área («Coordinación»); el entrenador, con su
 * nombre corto («Marta L.»). La firma se guarda con el aviso.
 */
@Service
@Transactional(readOnly = true)
public class AnnouncementService {

  /** Personas que devuelve como mucho el buscador de destinatarios. */
  static final int MAX_RECIPIENTS = 20;

  /** Roles del panel que pueden a cada destinatario, en el orden en que eligen la firma. */
  private static final Map<Audience, List<String>> PANEL_ROLES =
      Map.of(
          Audience.CLUB, List.of(COORDINATOR, COMMUNICATIONS, ADMIN),
          Audience.TEAM, List.of(COORDINATOR, ADMIN),
          Audience.PERSON, List.of(COORDINATOR, TREASURER, ADMIN));

  /** La firma de quien publica desde el panel. */
  private static final Map<String, String> AREAS =
      Map.of(
          COORDINATOR, "Coordinación",
          COMMUNICATIONS, "Comunicación",
          TREASURER, "Tesorería",
          ADMIN, "Administración");

  private final AnnouncementRepository announcements;
  private final Coaching coaching;
  private final CurrentUser currentUser;
  private final EntityManager entityManager;

  AnnouncementService(
      AnnouncementRepository announcements,
      Coaching coaching,
      CurrentUser currentUser,
      EntityManager entityManager) {
    this.announcements = announcements;
    this.coaching = coaching;
    this.currentUser = currentUser;
    this.entityManager = entityManager;
  }

  /**
   * Publica un aviso, si quien lo publica puede a ese destinatario.
   *
   * @throws InvalidFieldException si falta o sobra el equipo o la persona, o no existen (400)
   * @throws AccessDeniedException si no puede a ese destinatario (403)
   */
  @Transactional
  public AnnouncementResponse publish(AnnouncementRequest request) {
    var audience = request.audience();
    requireShape(request);
    var panelRoles = PANEL_ROLES.get(audience).toArray(String[]::new);
    Team team = null;
    Person recipient = null;
    switch (audience) {
      case CLUB -> {
        if (!Coaching.hasAny(panelRoles)) {
          throw new AccessDeniedException("No puedes publicar avisos a todo el club");
        }
      }
      case TEAM -> {
        coaching.requireTeam(request.teamId(), panelRoles);
        team = entityManager.find(Team.class, request.teamId());
        if (team == null) {
          throw new InvalidFieldException("teamId", "No existe equipo con id " + request.teamId());
        }
      }
      case PERSON -> {
        coaching.requirePerson(request.recipientId(), panelRoles);
        recipient = entityManager.find(Person.class, request.recipientId());
        if (recipient == null || recipient.isDeleted()) {
          throw new InvalidFieldException(
              "recipientId", "No existe persona con id " + request.recipientId());
        }
      }
    }
    var author = me();
    var announcement =
        new Announcement(
            author,
            signature(panelRoles, author),
            audience,
            team,
            recipient,
            request.title().strip(),
            request.body().strip(),
            Instant.now().truncatedTo(ChronoUnit.MICROS));
    return AnnouncementResponse.from(announcements.saveAndFlush(announcement));
  }

  /**
   * Los avisos que gestiono, del más reciente al más antiguo: la coordinación y la administración,
   * todos; el resto, los que ha publicado.
   */
  public PageResponse<AnnouncementResponse> search(
      Audience audience, Long teamId, Pageable pageable) {
    var authorId = Coaching.hasAny(COORDINATOR, ADMIN) ? null : me().getId();
    var page =
        announcements.search(
            audience,
            teamId,
            authorId,
            PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    return PageResponse.from(page, AnnouncementResponse::from);
  }

  /**
   * Borra un aviso de verdad: su autor, la coordinación o la administración.
   *
   * @throws ResourceNotFoundException si no existe (404)
   * @throws AccessDeniedException si no es suyo (403)
   */
  @Transactional
  public void delete(Long id) {
    var announcement =
        announcements
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("No existe aviso con id " + id));
    var mine = currentUser.id().map(announcement.getAuthor().getId()::equals).orElse(false);
    if (!mine && !Coaching.hasAny(COORDINATOR, ADMIN)) {
      throw new AccessDeniedException("Solo puedes borrar tus avisos");
    }
    announcements.delete(announcement);
  }

  /**
   * Personas a las que puedo mandar un aviso, por nombre: cualquiera sin borrar con un rol del
   * panel; el entrenador, solo las de los equipos que entrena en la temporada activa.
   */
  public List<AnnouncementRecipient> recipients(String search) {
    var pattern = LikePatterns.contains(search == null ? "" : search.strip());
    var byName =
        " p.deletedAt IS NULL AND (p.firstName LIKE :pattern ESCAPE '!'"
            + " OR p.lastName LIKE :pattern ESCAPE '!'"
            + " OR CONCAT(p.firstName, ' ', p.lastName) LIKE :pattern ESCAPE '!')"
            + " ORDER BY p.firstName, p.lastName, p.id";
    List<Person> people;
    if (Coaching.hasAny(PANEL_ROLES.get(Audience.PERSON).toArray(String[]::new))) {
      people =
          entityManager
              .createQuery("SELECT p FROM Person p WHERE" + byName, Person.class)
              .setParameter("pattern", pattern)
              .setMaxResults(MAX_RECIPIENTS)
              .getResultList();
    } else {
      var coach = coaching.coachPersonId();
      if (coach == null) {
        return List.of();
      }
      people =
          entityManager
              .createQuery(
                  "SELECT p FROM Person p WHERE p.id IN (SELECT m.person.id FROM TeamMembership"
                      + " m, TeamMembership c WHERE c.team = m.team AND c.person.id = :coach"
                      + " AND c.type = :type AND m.team.season.active = TRUE) AND"
                      + byName,
                  Person.class)
              .setParameter("pattern", pattern)
              .setParameter("coach", coach)
              .setParameter("type", MembershipType.COACH)
              .setMaxResults(MAX_RECIPIENTS)
              .getResultList();
    }
    return people.stream()
        .map(p -> new AnnouncementRecipient(p.getId(), p.getFirstName() + " " + p.getLastName()))
        .toList();
  }

  /** Antes de borrar un equipo, sus avisos: la clave no lleva {@code ON DELETE}. */
  @EventListener
  @Transactional
  public void onTeamDeleting(TeamDeletingEvent event) {
    announcements.deleteByTeamId(event.teamId());
  }

  /** {@code teamId} solo con {@code TEAM} y {@code recipientId} solo con {@code PERSON}. */
  private static void requireShape(AnnouncementRequest request) {
    var audience = request.audience();
    if (audience == Audience.TEAM && request.teamId() == null) {
      throw new InvalidFieldException("teamId", "Elige el equipo");
    }
    if (audience != Audience.TEAM && request.teamId() != null) {
      throw new InvalidFieldException("teamId", "Solo los avisos a un equipo llevan equipo");
    }
    if (audience == Audience.PERSON && request.recipientId() == null) {
      throw new InvalidFieldException("recipientId", "Elige la persona");
    }
    if (audience != Audience.PERSON && request.recipientId() != null) {
      throw new InvalidFieldException(
          "recipientId", "Solo los avisos a una persona llevan destinatario");
    }
  }

  /** El área del primer rol del panel que tiene; si no tiene ninguno, su nombre corto. */
  private static String signature(String[] panelRoles, User author) {
    for (var role : panelRoles) {
      if (Coaching.hasAny(role)) {
        return AREAS.get(role);
      }
    }
    return author.getPerson() == null
        ? author.getEmail()
        : PublicPerson.from(author.getPerson()).displayName();
  }

  private User me() {
    return currentUser
        .id()
        .map(id -> entityManager.find(User.class, id))
        .orElseThrow(() -> new AccessDeniedException("Sin sesión"));
  }
}
