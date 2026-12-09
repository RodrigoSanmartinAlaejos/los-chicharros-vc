package com.loschicharros.api.people;

import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.people.dto.GuardianContact;
import com.loschicharros.api.people.dto.GuardianshipRequest;
import com.loschicharros.api.people.dto.GuardianshipResponse;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tutelas de los menores (H31): la coordinación y el administrador dicen qué adulto es madre, padre
 * o tutor legal de cada menor. El rol {@code GUARDIAN} de una cuenta sale siempre de aquí: la
 * cuenta lo gana con su primera tutela y lo pierde al quitarle la última. El rol nuevo vale desde
 * el siguiente access token, como cualquier cambio de roles (H26).
 */
@Service
@Transactional(readOnly = true)
public class GuardianshipService {

  private final GuardianshipRepository guardianships;
  private final PersonRepository people;
  private final UserRepository users;
  private final Clock clock;

  @Autowired
  public GuardianshipService(
      GuardianshipRepository guardianships, PersonRepository people, UserRepository users) {
    this(guardianships, people, users, Clock.systemUTC());
  }

  GuardianshipService(
      GuardianshipRepository guardianships,
      PersonRepository people,
      UserRepository users,
      Clock clock) {
    this.guardianships = guardianships;
    this.people = people;
    this.users = users;
    this.clock = clock;
  }

  /**
   * Tutores del menor, en el orden en que se registraron, con si tienen cuenta. Un adulto no tiene
   * ninguno.
   *
   * @param minorId persona de la ruta
   * @return sus tutelas, sin las de tutores borrados
   * @throws ResourceNotFoundException si la persona no existe o está borrada
   */
  public List<GuardianshipResponse> findOfMinor(Long minorId) {
    person(minorId);
    var found = guardianships.findActiveOfMinor(minorId);
    var withAccount =
        users.personIdsWithAccount(found.stream().map(g -> g.getGuardian().getId()).toList());
    return found.stream()
        .map(g -> GuardianshipResponse.from(g, withAccount.contains(g.getGuardian().getId())))
        .toList();
  }

  /**
   * Registra un tutor del menor. Si el tutor tiene cuenta, gana el rol {@code GUARDIAN}.
   *
   * @param minorId persona de la ruta, que tiene que ser menor
   * @param request tutor, que tiene que ser adulto, y relación
   * @return la tutela creada
   * @throws ResourceNotFoundException si la persona de la ruta no existe o está borrada
   * @throws InvalidFieldException en {@code guardianId} si la persona de la ruta no es menor, si el
   *     tutor no existe o no es adulto, o si falta alguna fecha de nacimiento
   * @throws ConflictException si esa tutela ya existe
   */
  @Transactional
  public GuardianshipResponse add(Long minorId, GuardianshipRequest request) {
    var minor = person(minorId);
    var today = LocalDate.now(clock.withZone(ClubTime.ZONE));
    var minorIsAdult = minor.isAdultOn(today);
    if (minorIsAdult == null) {
      throw invalid(
          "Falta la fecha de nacimiento de "
              + fullName(minor)
              + ": sin ella no se puede comprobar que es menor");
    }
    if (minorIsAdult) {
      throw invalid(fullName(minor) + " es mayor de edad: solo los menores tienen tutores");
    }
    var guardian =
        people
            .findByIdAndDeletedAtIsNull(request.guardianId())
            .orElseThrow(() -> invalid("No existe la persona con id " + request.guardianId()));
    var guardianIsAdult = guardian.isAdultOn(today);
    if (guardianIsAdult == null) {
      throw invalid(
          "Falta la fecha de nacimiento de "
              + fullName(guardian)
              + ": sin ella no se puede comprobar que es adulta");
    }
    if (!guardianIsAdult) {
      throw invalid(fullName(guardian) + " es menor de edad: un tutor tiene que ser adulto");
    }
    if (guardianships.existsByGuardianIdAndMinorId(guardian.getId(), minorId)) {
      throw new ConflictException(
          "guardianId", fullName(guardian) + " ya está entre los tutores de " + fullName(minor));
    }
    var saved = guardianships.save(new Guardianship(guardian, minor, request.relationship()));
    var account = users.findByPersonIdAndDeletedAtIsNull(guardian.getId());
    account.ifPresent(user -> user.addRole(Role.GUARDIAN));
    return GuardianshipResponse.from(saved, account.isPresent());
  }

  /**
   * Quita un tutor del menor. Si era la última tutela del tutor, su cuenta pierde {@code GUARDIAN}.
   *
   * @param minorId persona de la ruta
   * @param guardianshipId tutela de ese menor
   * @throws ResourceNotFoundException si la persona no existe o está borrada, o si la tutela no es
   *     suya
   */
  @Transactional
  public void remove(Long minorId, Long guardianshipId) {
    person(minorId);
    var guardianship =
        guardianships
            .findByIdAndMinorId(guardianshipId, minorId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "No existe esa tutela en la persona con id " + minorId));
    var guardianId = guardianship.getGuardian().getId();
    guardianships.delete(guardianship);
    guardianships.flush();
    syncGuardianRole(guardianId);
  }

  /**
   * Los tutores de esos menores, con su nombre, su relación y su teléfono, para la plantilla
   * privada del entrenador (H33).
   *
   * @param minorIds personas de la plantilla que son menores
   * @return por menor, sus tutores sin borrar; un menor sin tutores no está en el mapa
   */
  public Map<Long, List<GuardianContact>> contactsOf(Collection<Long> minorIds) {
    if (minorIds.isEmpty()) {
      return Map.of();
    }
    return guardianships.findActiveOfMinors(minorIds).stream()
        .collect(
            Collectors.groupingBy(
                g -> g.getMinor().getId(),
                Collectors.mapping(GuardianContact::from, Collectors.toList())));
  }

  /**
   * Si la persona es tutora de algún menor sin borrar: su cuenta nace con {@code GUARDIAN} (H22).
   */
  public boolean isGuardian(Long personId) {
    return guardianships.isGuardianOfSomeone(personId);
  }

  /**
   * Al borrar un menor, sus tutelas se quedan para el historial, pero ya no cuentan: el tutor que
   * no tenga otra pierde {@code GUARDIAN}.
   */
  @EventListener
  @Transactional
  public void onPersonDeleted(PersonDeletedEvent event) {
    guardianships.findByMinorId(event.personId()).stream()
        .map(g -> g.getGuardian().getId())
        .distinct()
        .forEach(this::syncGuardianRole);
  }

  private void syncGuardianRole(Long guardianId) {
    users
        .findByPersonIdAndDeletedAtIsNull(guardianId)
        .ifPresent(user -> {
          if (guardianships.isGuardianOfSomeone(guardianId)) {
            user.addRole(Role.GUARDIAN);
          } else {
            user.removeRole(Role.GUARDIAN);
          }
        });
  }

  private Person person(Long id) {
    return people
        .findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new ResourceNotFoundException("persona", id));
  }

  private static InvalidFieldException invalid(String message) {
    return new InvalidFieldException("guardianId", message);
  }

  private static String fullName(Person person) {
    return person.getFirstName() + " " + person.getLastName();
  }
}
