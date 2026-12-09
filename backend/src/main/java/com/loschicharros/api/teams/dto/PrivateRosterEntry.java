package com.loschicharros.api.teams.dto;

import com.loschicharros.api.people.dto.GuardianContact;
import com.loschicharros.api.people.dto.PersonResponse;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import java.util.List;

/**
 * Una persona de la plantilla con sus datos privados (contrato OpenAPI, {@code PrivateRosterEntry};
 * H33): apellidos, fecha de nacimiento y teléfono y, si es menor, sus tutores.
 *
 * @param guardians vacía si la persona es adulta o no tiene tutores registrados
 */
public record PrivateRosterEntry(
    Long membershipId,
    PersonResponse person,
    MembershipType type,
    Integer shirtNumber,
    String position,
    List<GuardianContact> guardians) {

  public static PrivateRosterEntry from(
      TeamMembership membership, List<GuardianContact> guardians) {
    return new PrivateRosterEntry(
        membership.getId(),
        PersonResponse.from(membership.getPerson()),
        membership.getType(),
        membership.getShirtNumber(),
        membership.getPosition(),
        guardians);
  }
}
