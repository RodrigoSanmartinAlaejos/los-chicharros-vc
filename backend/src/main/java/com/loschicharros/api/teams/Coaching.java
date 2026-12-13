package com.loschicharros.api.teams;

import com.loschicharros.api.common.audit.CurrentUser;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import java.util.Arrays;
import java.util.Collection;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * «Lo suyo» del entrenador (H33): el {@code @PreAuthorize} deja pasar a {@code COACH} junto a los
 * roles de gestión, porque el interceptor que comprueba el permiso antes que el cuerpo (H28) no
 * conoce los parámetros. Después, el controlador pregunta aquí si es su equipo. Quien tiene uno de
 * los roles de gestión de esa ruta no pasa por esta comprobación; el entrenador recibe 403 en un
 * equipo que no entrena. Los equipos son públicos, así que el 403 no revela nada (al contrario que
 * un menor ajeno, que da 404 en H32).
 */
@Component
@Transactional(readOnly = true)
public class Coaching {

  private final CurrentUser currentUser;
  private final UserRepository users;
  private final TeamMembershipRepository memberships;

  Coaching(CurrentUser currentUser, UserRepository users, TeamMembershipRepository memberships) {
    this.currentUser = currentUser;
    this.users = users;
    this.memberships = memberships;
  }

  /**
   * Comprueba que la cuenta entrena ese equipo, salvo que tenga uno de los roles de gestión.
   *
   * @param teamId equipo de la ruta
   * @param managerRoles roles que pueden sobre cualquier equipo (sin {@code ROLE_})
   * @throws AccessDeniedException si solo es entrenador y no entrena ese equipo
   */
  public void requireTeam(Long teamId, String... managerRoles) {
    if (hasAny(managerRoles)) {
      return;
    }
    var coach = coachPersonId();
    if (coach == null
        || !memberships.existsByTeamIdAndPersonIdAndType(teamId, coach, MembershipType.COACH)) {
      throw new AccessDeniedException("No entrenas este equipo");
    }
  }

  /**
   * Comprueba que la cuenta entrena alguno de esos equipos (los dos de un partido, H38), salvo que
   * tenga uno de los roles de gestión.
   *
   * @param teamIds equipos (el local y el visitante)
   * @param managerRoles roles que pueden sobre cualquier equipo (sin {@code ROLE_})
   * @throws AccessDeniedException si solo es entrenador y no entrena ninguno
   */
  public void requireAnyTeam(Collection<Long> teamIds, String... managerRoles) {
    if (hasAny(managerRoles)) {
      return;
    }
    var coach = coachPersonId();
    if (coach == null
        || teamIds.stream()
            .noneMatch(team ->
                memberships.existsByTeamIdAndPersonIdAndType(team, coach, MembershipType.COACH))) {
      throw new AccessDeniedException("No entrenas a ninguno de los dos equipos");
    }
  }

  /**
   * Comprueba que la persona juega o entrena en uno de los equipos de la temporada activa que
   * entrena la cuenta, salvo que tenga uno de los roles de gestión.
   *
   * @param personId persona de la ruta
   * @param managerRoles roles que pueden sobre cualquier persona (sin {@code ROLE_})
   * @throws AccessDeniedException si solo es entrenador y la persona no es de sus equipos
   */
  public void requirePerson(Long personId, String... managerRoles) {
    if (hasAny(managerRoles)) {
      return;
    }
    var coach = coachPersonId();
    if (coach == null || !memberships.isInATeamCoachedBy(personId, coach, MembershipType.COACH)) {
      throw new AccessDeniedException("No es de ninguno de tus equipos");
    }
  }

  /** La persona de la cuenta, si tiene el rol de entrenador y una persona; si no, {@code null}. */
  public Long coachPersonId() {
    if (!hasAny(Roles.COACH)) {
      return null;
    }
    return currentUser
        .id()
        .flatMap(users::findById)
        .map(User::getPerson)
        .map(person -> person.getId())
        .orElse(null);
  }

  /**
   * Si la cuenta de la petición tiene alguno de esos roles.
   *
   * @param roles roles sin {@code ROLE_}
   * @return {@code true} si tiene al menos uno
   */
  public static boolean hasAny(String... roles) {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null) {
      return false;
    }
    var wanted = Arrays.stream(roles).map(role -> "ROLE_" + role).toList();
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .anyMatch(wanted::contains);
  }
}
