package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;

/**
 * Un equipo mío o de un menor a mi cargo (contrato OpenAPI, {@code MyTeam}; H30): quién está en él,
 * como jugador o entrenador, y con qué dorsal.
 *
 * @param mine {@code true} si la pertenencia es mía; {@code false} si es de un menor a mi cargo
 */
public record MyTeam(
    TeamSummary team, PublicPerson person, MembershipType type, boolean mine, Integer shirtNumber) {

  public static MyTeam from(TeamMembership membership, boolean mine) {
    return new MyTeam(
        TeamSummary.from(membership.getTeam()),
        PublicPerson.from(membership.getPerson()),
        membership.getType(),
        mine,
        membership.getShirtNumber());
  }
}
