package com.loschicharros.api.people.dto;

import com.loschicharros.api.people.Guardianship;
import com.loschicharros.api.people.Relationship;

/**
 * Un tutor de un menor en la plantilla privada (contrato OpenAPI, {@code GuardianContact}; H33): su
 * nombre, qué es del menor y su teléfono, para que el entrenador sepa a quién llamar.
 */
public record GuardianContact(String fullName, Relationship relationship, String phone) {

  public static GuardianContact from(Guardianship guardianship) {
    var guardian = guardianship.getGuardian();
    return new GuardianContact(
        guardian.getFirstName() + " " + guardian.getLastName(),
        guardianship.getRelationship(),
        guardian.getPhone());
  }
}
