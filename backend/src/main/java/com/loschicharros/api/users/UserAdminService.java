package com.loschicharros.api.users;

import com.loschicharros.api.auth.RefreshTokenService;
import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.persistence.LikePatterns;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.people.GuardianshipService;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.users.dto.UserCreateRequest;
import com.loschicharros.api.users.dto.UserPatchRequest;
import com.loschicharros.api.users.dto.UserResponse;
import com.loschicharros.api.users.dto.UserRolesRequest;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuentas del club desde el panel del administrador: alta e invitación (H22), búsqueda, ficha,
 * activar o desactivar, cambiar el email y los roles (H26). Una cuenta es de una persona adulta:
 * los menores no tienen cuenta (RNF-19), y el rol de tutor lo dan las tutelas, no el administrador.
 */
@Service
@Transactional(readOnly = true)
public class UserAdminService {

  private static final Sort ORDER = Sort.by("email").and(Sort.by("id"));

  private final UserRepository users;
  private final AccountTokenService tokens;
  private final EntityManager entityManager;
  private final ApplicationEventPublisher events;
  private final RefreshTokenService refreshTokens;
  private final GuardianshipService guardianships;
  private final DeletionRequestService deletionRequests;
  private final Clock clock;

  @Autowired
  public UserAdminService(
      UserRepository users,
      AccountTokenService tokens,
      EntityManager entityManager,
      ApplicationEventPublisher events,
      RefreshTokenService refreshTokens,
      GuardianshipService guardianships,
      DeletionRequestService deletionRequests) {
    this(
        users,
        tokens,
        entityManager,
        events,
        refreshTokens,
        guardianships,
        deletionRequests,
        Clock.systemUTC());
  }

  UserAdminService(
      UserRepository users,
      AccountTokenService tokens,
      EntityManager entityManager,
      ApplicationEventPublisher events,
      RefreshTokenService refreshTokens,
      GuardianshipService guardianships,
      DeletionRequestService deletionRequests,
      Clock clock) {
    this.users = users;
    this.tokens = tokens;
    this.entityManager = entityManager;
    this.events = events;
    this.refreshTokens = refreshTokens;
    this.guardianships = guardianships;
    this.deletionRequests = deletionRequests;
    this.clock = clock;
  }

  /**
   * Página de cuentas sin borrar, por email, que contienen el texto en el email o en el nombre de
   * su persona y tienen ese rol (H26). El orden que llegue en la petición se ignora.
   *
   * @param search texto que se busca sin distinguir mayúsculas ni tildes; sin texto, todas
   * @param role rol que deben tener, o {@code null} para todos
   * @param pageable página y tamaño
   * @return las cuentas, con la caducidad de la invitación de las que siguen pendientes
   */
  public PageResponse<UserResponse> search(String search, Role role, Pageable pageable) {
    var page =
        users.search(
            LikePatterns.contains(search),
            role,
            PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDER));
    var ids = page.getContent().stream().map(User::getId).toList();
    var expirations = tokens.usableExpirations(ids, AccountTokenType.INVITATION);
    var deletions = deletionRequests.withPendingRequest(ids);
    return PageResponse.from(
        page,
        user ->
            UserResponse.from(
                user, expirations.get(user.getId()), deletions.contains(user.getId())));
  }

  /**
   * Una cuenta con su persona, sus roles y la caducidad de la invitación (la ficha, H26).
   *
   * @param id cuenta
   * @return la cuenta
   * @throws ResourceNotFoundException si no existe o está borrada
   */
  public UserResponse findById(Long id) {
    return response(account(id));
  }

  /**
   * Activa o desactiva la cuenta y cambia su email (H26). Desactivarla cierra todas sus sesiones;
   * activarla no las devuelve.
   *
   * @param id cuenta
   * @param request lo que cambia; lo que llega a {@code null} se queda igual
   * @return la cuenta cambiada
   * @throws ResourceNotFoundException si no existe o está borrada
   * @throws InvalidFieldException si no llega nada que cambiar o el email está vacío
   * @throws ConflictException si el email ya lo usa otra cuenta o si se desactiva al último
   *     administrador activo
   */
  @Transactional
  public UserResponse update(Long id, UserPatchRequest request) {
    if (request.active() == null && request.email() == null) {
      throw new InvalidFieldException("email", "Indica el email nuevo o si la cuenta está activa");
    }
    var user = account(id);
    if (request.email() != null) {
      if (request.email().isBlank()) {
        throw new InvalidFieldException("email", "Escribe el email");
      }
      var email = User.normalizeEmail(request.email());
      if (!email.equals(user.getEmail())) {
        if (users.existsByEmail(email)) {
          throw new ConflictException("email", "Este email ya lo usa otra cuenta");
        }
        user.changeEmail(email);
      }
    }
    if (Boolean.FALSE.equals(request.active()) && user.isActive()) {
      if (user.getRoles().contains(Role.ADMIN)) {
        requireAnotherActiveAdmin(user, "active", "No puedes desactivar al último administrador");
      }
      user.setActive(false);
      refreshTokens.endAllSessions(user.getId());
    } else if (Boolean.TRUE.equals(request.active())) {
      user.setActive(true);
    }
    users.flush();
    return response(user);
  }

  /**
   * Sustituye los roles de la cuenta (H26). {@code GUARDIAN} no se pone ni se quita a mano: si la
   * cuenta ya lo tenía, lo conserva. Los cambios valen desde el siguiente access token.
   *
   * @param id cuenta
   * @param request roles nuevos, sin {@code GUARDIAN}
   * @return la cuenta con sus roles nuevos
   * @throws ResourceNotFoundException si no existe o está borrada
   * @throws InvalidFieldException si se pide {@code GUARDIAN} o la cuenta se queda sin roles
   * @throws ConflictException si se quita el rol al último administrador activo
   */
  @Transactional
  public UserResponse replaceRoles(Long id, UserRolesRequest request) {
    if (request.roles().contains(Role.GUARDIAN)) {
      throw new InvalidFieldException(
          "roles", "El rol de tutor no se pone a mano: lo dan las tutelas");
    }
    var user = account(id);
    var roles = EnumSet.noneOf(Role.class);
    roles.addAll(request.roles());
    if (user.getRoles().contains(Role.GUARDIAN)) {
      roles.add(Role.GUARDIAN);
    }
    if (roles.isEmpty()) {
      throw new InvalidFieldException("roles", "Marca al menos un rol");
    }
    if (user.isActive() && user.getRoles().contains(Role.ADMIN) && !roles.contains(Role.ADMIN)) {
      requireAnotherActiveAdmin(
          user, "roles", "No puedes quitar el rol al último administrador del club");
    }
    user.replaceRoles(roles);
    users.flush();
    return response(user);
  }

  /**
   * Crea la cuenta de una persona adulta, sin contraseña, y le envía la invitación de 7 días. Si la
   * persona ya es tutora de algún menor, la cuenta nace con {@code GUARDIAN} (H31).
   *
   * @param request persona, email y roles
   * @return la cuenta creada, con la invitación pendiente
   * @throws InvalidFieldException si se pide el rol {@code GUARDIAN} o si la persona no existe, no
   *     tiene fecha de nacimiento o es menor
   * @throws ConflictException si el email ya lo usa otra cuenta o la persona ya tiene una
   */
  @Transactional
  public UserResponse create(UserCreateRequest request) {
    if (request.roles().contains(Role.GUARDIAN)) {
      throw new InvalidFieldException(
          "roles", "El rol de tutor no se pone a mano: lo dan las tutelas");
    }
    var person = adultPerson(request.personId());
    var email = User.normalizeEmail(request.email());
    if (users.existsByEmail(email)) {
      throw new ConflictException("email", "Este email ya lo usa otra cuenta");
    }
    if (users.existsByPersonId(person.getId())) {
      throw new ConflictException("personId", fullName(person) + " ya tiene cuenta");
    }
    var user = User.invite(person, email);
    request.roles().forEach(user::addRole);
    if (guardianships.isGuardian(person.getId())) {
      user.addRole(Role.GUARDIAN);
    }
    users.save(user);
    var invitation = invite(user);
    return UserResponse.from(user, invitation.expiresAt(), false);
  }

  /**
   * Envía una invitación nueva de 7 días y anula la anterior, que deja de servir.
   *
   * @param id cuenta
   * @throws ResourceNotFoundException si la cuenta no existe
   * @throws ConflictException si la cuenta ya tiene contraseña
   */
  @Transactional
  public void resendInvitation(Long id) {
    var user = account(id);
    if (!user.isInvitationPending()) {
      throw new ConflictException("La cuenta ya tiene contraseña: no hace falta invitarla");
    }
    invite(user);
  }

  private User account(Long id) {
    return users
        .findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new ResourceNotFoundException("cuenta", id));
  }

  private UserResponse response(User user) {
    var expirations = tokens.usableExpirations(List.of(user.getId()), AccountTokenType.INVITATION);
    var deletion = deletionRequests.withPendingRequest(List.of(user.getId()));
    return UserResponse.from(user, expirations.get(user.getId()), !deletion.isEmpty());
  }

  /** El club no se puede quedar sin ningún administrador activo (bloquea a los que hay). */
  private void requireAnotherActiveAdmin(User user, String field, String message) {
    var admins = users.lockActiveWithRole(Role.ADMIN);
    if (admins.stream().noneMatch(admin -> !admin.getId().equals(user.getId()))) {
      throw new ConflictException(field, message);
    }
  }

  private AccountTokenService.IssuedToken invite(User user) {
    var issued = tokens.issue(user, AccountTokenType.INVITATION);
    var firstName = user.getPerson() == null ? "" : user.getPerson().getFirstName();
    events.publishEvent(
        new InvitationIssued(user.getEmail(), firstName, issued.value(), issued.expiresAt()));
    return issued;
  }

  private Person adultPerson(Long personId) {
    var person = entityManager.find(Person.class, personId);
    if (person == null || person.isDeleted()) {
      throw new InvalidFieldException("personId", "No existe la persona con id " + personId);
    }
    if (person.getBirthDate() == null) {
      throw new InvalidFieldException(
          "personId",
          "Falta la fecha de nacimiento de "
              + fullName(person)
              + ": sin ella no se puede comprobar que es adulta");
    }
    var today = LocalDate.now(clock.withZone(ClubTime.ZONE));
    if (!person.isAdultOn(today)) {
      throw new InvalidFieldException(
          "personId", fullName(person) + " es menor de edad: los menores no tienen cuenta");
    }
    return person;
  }

  private static String fullName(Person person) {
    return person.getFirstName() + " " + person.getLastName();
  }
}
