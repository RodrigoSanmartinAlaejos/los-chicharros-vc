package com.loschicharros.api.users.dto;

import com.loschicharros.api.people.dto.PersonResponse;
import com.loschicharros.api.users.Role;
import com.loschicharros.api.users.User;
import java.time.Instant;
import java.util.Set;

/**
 * Cuenta tal como la ve el administrador (contrato OpenAPI, {@code UserResponse}).
 *
 * @param person persona de la cuenta; {@code null} en el administrador inicial
 * @param invitationPending {@code true} mientras no ha creado su contraseña
 * @param invitationExpiresAt cuándo caduca la invitación que todavía sirve; {@code null} si no está
 *     pendiente o ya caducó
 * @param deletionRequested {@code true} si tiene una petición de borrado pendiente (H37; hasta
 *     entonces, siempre {@code false})
 */
public record UserResponse(
    Long id,
    String email,
    PersonResponse person,
    Set<Role> roles,
    boolean active,
    boolean invitationPending,
    Instant invitationExpiresAt,
    boolean deletionRequested) {

  public static UserResponse from(User user, Instant invitationExpiresAt) {
    var pending = user.isInvitationPending();
    return new UserResponse(
        user.getId(),
        user.getEmail(),
        user.getPerson() == null ? null : PersonResponse.from(user.getPerson()),
        user.getRoles(),
        user.isActive(),
        pending,
        pending ? invitationExpiresAt : null,
        false);
  }
}
