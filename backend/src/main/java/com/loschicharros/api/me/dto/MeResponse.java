package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.PersonResponse;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.User;
import java.util.Set;

/**
 * Mi cuenta (contrato OpenAPI, {@code MeResponse}, H29): la cuenta de la sesión, sus roles y su
 * persona con todos sus datos.
 *
 * @param person nula solo en el administrador inicial, que no tiene persona
 */
public record MeResponse(Long id, String email, Set<Role> roles, PersonResponse person) {

  public static MeResponse from(User user) {
    return new MeResponse(
        user.getId(),
        user.getEmail(),
        user.getRoles(),
        user.getPerson() == null ? null : PersonResponse.from(user.getPerson()));
  }
}
