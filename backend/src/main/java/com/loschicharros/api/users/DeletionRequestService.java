package com.loschicharros.api.users;

import com.loschicharros.api.auth.RefreshTokenService;
import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.error.UnauthorizedException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.storage.StoredImages;
import com.loschicharros.api.users.dto.DeletionRequestResponse;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Peticiones de borrado de datos (H37, RNF-20, derecho de supresión). Cualquier cuenta pide el
 * borrado de sus datos y el administrador la atiende antes de 30 días: la persona queda anonimizada
 * («Persona eliminada»), la cuenta desactivada, sin roles, tokens ni sesiones, sus tutelas y los
 * avisos dirigidos a ella se borran, y sus partidos, plantillas y clasificaciones se quedan.
 */
@Service
@Transactional(readOnly = true)
public class DeletionRequestService {

  /** Dominio reservado (RFC 2606) para el email de una cuenta borrada, que nadie puede usar. */
  private static final String DELETED_EMAIL = "borrada-%d@cuenta-borrada.invalid";

  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.of("es")).withZone(ClubTime.ZONE);

  private final DeletionRequestRepository requests;
  private final UserRepository users;
  private final AccountTokenRepository accountTokens;
  private final RefreshTokenService refreshTokens;
  private final StoredImages images;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  DeletionRequestService(
      DeletionRequestRepository requests,
      UserRepository users,
      AccountTokenRepository accountTokens,
      RefreshTokenService refreshTokens,
      StoredImages images,
      EntityManager entityManager) {
    this(requests, users, accountTokens, refreshTokens, images, entityManager, Clock.systemUTC());
  }

  DeletionRequestService(
      DeletionRequestRepository requests,
      UserRepository users,
      AccountTokenRepository accountTokens,
      RefreshTokenService refreshTokens,
      StoredImages images,
      EntityManager entityManager,
      Clock clock) {
    this.requests = requests;
    this.users = users;
    this.accountTokens = accountTokens;
    this.refreshTokens = refreshTokens;
    this.images = images;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * Pide el borrado de los datos de mi cuenta, con 30 días de plazo.
   *
   * @param userId cuenta de la sesión
   * @return la petición creada
   * @throws UnauthorizedException si la cuenta ya no existe o no puede entrar
   * @throws ConflictException si ya tiene una petición pendiente
   */
  @Transactional
  public DeletionRequestResponse request(long userId) {
    var user =
        users
            .findById(userId)
            .filter(User::canLogIn)
            .orElseThrow(() -> new UnauthorizedException("Tu sesión ya no es válida"));
    requests
        .findFirstByUserIdAndCompletedAtIsNull(userId)
        .ifPresent(pending -> {
          throw new ConflictException(
              "Ya pediste el borrado de tus datos el "
                  + DAY.format(pending.getRequestedAt())
                  + ": el club la atenderá antes del "
                  + DAY.format(pending.getDueAt()));
        });
    var request = requests.save(new DeletionRequest(user, now()));
    return DeletionRequestResponse.from(request);
  }

  /**
   * Cuándo pidió la cuenta el borrado de sus datos, si tiene una petición pendiente (H37, «Mi
   * perfil»).
   *
   * @param userId cuenta
   * @return la fecha de la petición pendiente, o vacío si no tiene ninguna
   */
  public Optional<Instant> pendingSince(long userId) {
    return requests
        .findFirstByUserIdAndCompletedAtIsNull(userId)
        .map(DeletionRequest::getRequestedAt);
  }

  /**
   * De esas cuentas, las que tienen una petición pendiente (la lista de usuarios, H26).
   *
   * @param userIds cuentas
   * @return los ids de las que tienen una pendiente
   */
  public Set<Long> withPendingRequest(Collection<Long> userIds) {
    return userIds.isEmpty() ? Set.of() : Set.copyOf(requests.pendingUserIds(userIds));
  }

  /**
   * Las peticiones para el administrador.
   *
   * @param all {@code false} solo las pendientes, de la que vence antes a la que vence después;
   *     {@code true} también las atendidas, detrás
   * @return las peticiones
   */
  public List<DeletionRequestResponse> list(boolean all) {
    var found = all ? requests.findAllForAdmin() : requests.findPending();
    return found.stream().map(DeletionRequestResponse::from).toList();
  }

  /**
   * Atiende una petición: anonimiza la persona de la cuenta, desactiva la cuenta y le quita el
   * email, los roles, los tokens y las sesiones; borra sus tutelas y los avisos dirigidos a ella, y
   * la firma de sus avisos con su nombre pasa a «Persona eliminada». Partidos, plantillas y
   * clasificaciones se quedan.
   *
   * @param id petición
   * @param adminId administrador que la atiende
   * @return la petición atendida
   * @throws ResourceNotFoundException si no existe
   * @throws ConflictException si ya estaba atendida o si la cuenta es la del último administrador
   *     activo
   */
  @Transactional
  public DeletionRequestResponse complete(long id, long adminId) {
    var request =
        requests
            .lockById(id)
            .orElseThrow(() -> new ResourceNotFoundException("petición de borrado", id));
    if (request.isCompleted()) {
      throw new ConflictException("Esta petición ya está atendida");
    }
    var user = request.getUser();
    if (user.isActive() && user.getRoles().contains(Role.ADMIN)) {
      var admins = users.lockActiveWithRole(Role.ADMIN);
      if (admins.stream().noneMatch(admin -> !admin.getId().equals(user.getId()))) {
        throw new ConflictException(
            "Es la cuenta del único administrador activo: da antes el rol a otra cuenta");
      }
    }
    if (user.getPerson() != null) {
      erase(user, user.getPerson());
    }
    user.setActive(false);
    user.changeEmail(DELETED_EMAIL.formatted(user.getId()));
    user.replaceRoles(Set.of());
    accountTokens.deleteAllOfUser(user.getId());
    refreshTokens.deleteAllSessions(user.getId());
    request.complete(entityManager.getReference(User.class, adminId), now());
    users.flush();
    return DeletionRequestResponse.from(request);
  }

  /**
   * Borra lo que lleva el nombre de la persona y su texto libre, y la anonimiza. Sus convocatorias
   * y su asistencia se quedan, sin nombre, porque cuentan en las estadísticas del equipo; se borran
   * sus comentarios y sus motivos de ausencia (T22, RNF-49). Los comentarios que la persona
   * escribió al responder por un menor a su cargo son de la convocatoria del menor y se quedan
   * (decisión del usuario al empezar el sprint 23).
   */
  private void erase(User user, Person person) {
    var shortName = PublicPerson.from(person).displayName();
    entityManager
        .createQuery("DELETE FROM Guardianship g WHERE g.guardian.id = :personId")
        .setParameter("personId", person.getId())
        .executeUpdate();
    entityManager
        .createQuery("DELETE FROM Announcement a WHERE a.recipient.id = :personId")
        .setParameter("personId", person.getId())
        .executeUpdate();
    entityManager
        .createQuery(
            "UPDATE Announcement a SET a.authorName = :deleted"
                + " WHERE a.author.id = :userId AND a.authorName = :shortName")
        .setParameter("deleted", Person.DELETED_NAME)
        .setParameter("userId", user.getId())
        .setParameter("shortName", shortName)
        .executeUpdate();
    entityManager
        .createQuery("UPDATE CallUp c SET c.comment = NULL WHERE c.person.id = :personId")
        .setParameter("personId", person.getId())
        .executeUpdate();
    entityManager
        .createQuery("UPDATE Attendance a SET a.absenceReason = NULL WHERE a.person.id = :personId")
        .setParameter("personId", person.getId())
        .executeUpdate();
    images.deleteAfterCommit(person.getPhotoUrl());
    person.anonymize();
  }

  private Instant now() {
    return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
  }
}
