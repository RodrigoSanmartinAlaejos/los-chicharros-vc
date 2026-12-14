package com.loschicharros.api.callups.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;

/**
 * Jugador que se puede convocar (contrato OpenAPI, {@code CallUpCandidate}; H44).
 *
 * @param team su equipo
 * @param shirtNumber su dorsal en ese equipo, si tiene
 * @param inRoster si es de la plantilla del equipo que convoca
 */
public record CallUpCandidate(
    PublicPerson person, TeamSummary team, Integer shirtNumber, boolean inRoster) {

  public static CallUpCandidate from(TeamMembership membership, boolean inRoster) {
    return new CallUpCandidate(
        PublicPerson.from(membership.getPerson()),
        TeamSummary.from(membership.getTeam()),
        membership.getShirtNumber(),
        inRoster);
  }
}
