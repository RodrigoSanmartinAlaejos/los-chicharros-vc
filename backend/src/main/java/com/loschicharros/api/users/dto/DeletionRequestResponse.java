package com.loschicharros.api.users.dto;

import com.loschicharros.api.users.DeletionRequest;
import java.time.Instant;

/**
 * Una petición de borrado de datos (contrato OpenAPI, {@code DeletionRequestResponse}; H37).
 *
 * @param dueAt 30 días después de {@code requestedAt} (RNF-20)
 * @param completedAt cuándo se atendió; {@code null} si sigue pendiente
 */
public record DeletionRequestResponse(
    Long id, Account user, Instant requestedAt, Instant dueAt, Instant completedAt) {

  /**
   * La cuenta que la pidió.
   *
   * @param fullName nombre y apellidos de su persona; «Persona eliminada» si ya se atendió y {@code
   *     null} si la cuenta no tiene persona
   */
  public record Account(Long id, String email, String fullName) {}

  public static DeletionRequestResponse from(DeletionRequest request) {
    var user = request.getUser();
    var person = user.getPerson();
    var fullName =
        person == null ? null : (person.getFirstName() + " " + person.getLastName()).strip();
    return new DeletionRequestResponse(
        request.getId(),
        new Account(user.getId(), user.getEmail(), fullName),
        request.getRequestedAt(),
        request.getDueAt(),
        request.getCompletedAt());
  }
}
