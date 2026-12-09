package com.loschicharros.api.people.dto;

import com.loschicharros.api.people.Guardianship;
import com.loschicharros.api.people.Relationship;

/**
 * Un tutor de un menor (contrato OpenAPI, {@code GuardianshipResponse}; H31), con todos sus datos y
 * si tiene cuenta: solo lo ven la coordinación y el administrador.
 */
public record GuardianshipResponse(
    Long id, PersonResponse guardian, Relationship relationship, boolean hasAccount) {

  public static GuardianshipResponse from(Guardianship guardianship, boolean hasAccount) {
    return new GuardianshipResponse(
        guardianship.getId(),
        PersonResponse.from(guardianship.getGuardian()),
        guardianship.getRelationship(),
        hasAccount);
  }
}
