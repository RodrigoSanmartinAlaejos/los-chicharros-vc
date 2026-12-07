package com.loschicharros.api.users;

import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.users.dto.UserCreateRequest;
import com.loschicharros.api.users.dto.UserResponse;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuentas del club desde el panel del administrador (H22; H26 añadirá la búsqueda, la edición y los
 * roles). Una cuenta es de una persona adulta: los menores no tienen cuenta (RNF-19), y el rol de
 * tutor lo dan las tutelas, no el administrador.
 */
@Service
@Transactional(readOnly = true)
public class UserAdminService {

  /** Edad desde la que una persona puede tener cuenta (RNF-19). */
  static final int ADULT_AGE = 18;

  private static final Sort ORDER = Sort.by("email").and(Sort.by("id"));

  private final UserRepository users;
  private final AccountTokenService tokens;
  private final EntityManager entityManager;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  @Autowired
  public UserAdminService(
      UserRepository users,
      AccountTokenService tokens,
      EntityManager entityManager,
      ApplicationEventPublisher events) {
    this(users, tokens, entityManager, events, Clock.systemUTC());
  }

  UserAdminService(
      UserRepository users,
      AccountTokenService tokens,
      EntityManager entityManager,
      ApplicationEventPublisher events,
      Clock clock) {
    this.users = users;
    this.tokens = tokens;
    this.entityManager = entityManager;
    this.events = events;
    this.clock = clock;
  }

  /**
   * Página de cuentas sin borrar, por email. El orden que llegue en la petición se ignora.
   *
   * @param pageable página y tamaño
   * @return las cuentas, con la caducidad de la invitación de las que siguen pendientes
   */
  public PageResponse<UserResponse> list(Pageable pageable) {
    var page =
        users.findByDeletedAtIsNull(
            PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDER));
    var ids = page.getContent().stream().map(User::getId).toList();
    var expirations = tokens.usableExpirations(ids, AccountTokenType.INVITATION);
    return PageResponse.from(page, user -> UserResponse.from(user, expirations.get(user.getId())));
  }

  /**
   * Crea la cuenta de una persona adulta, sin contraseña, y le envía la invitación de 7 días.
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
    users.save(user);
    var invitation = invite(user);
    return UserResponse.from(user, invitation.expiresAt());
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
    var user =
        users
            .findByIdAndDeletedAtIsNull(id)
            .orElseThrow(() -> new ResourceNotFoundException("cuenta", id));
    if (!user.isInvitationPending()) {
      throw new ConflictException("La cuenta ya tiene contraseña: no hace falta invitarla");
    }
    invite(user);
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
    if (person.getBirthDate().plusYears(ADULT_AGE).isAfter(today)) {
      throw new InvalidFieldException(
          "personId", fullName(person) + " es menor de edad: los menores no tienen cuenta");
    }
    return person;
  }

  private static String fullName(Person person) {
    return person.getFirstName() + " " + person.getLastName();
  }
}
