package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;

/**
 * Una pertenencia mía o de un menor a mi cargo en la exportación de mis datos (contrato OpenAPI,
 * {@code ExportedMembership}; H36): como {@link MyTeam}, pero de cualquier temporada.
 *
 * @param mine {@code true} si la pertenencia es mía; {@code false} si es de un menor a mi cargo
 * @param season nombre de la temporada, por ejemplo «2026-27»
 */
public record ExportedMembership(
    TeamSummary team,
    PublicPerson person,
    MembershipType type,
    boolean mine,
    Integer shirtNumber,
    String season) {

  public static ExportedMembership from(TeamMembership membership, boolean mine) {
    return new ExportedMembership(
        TeamSummary.from(membership.getTeam()),
        PublicPerson.from(membership.getPerson()),
        membership.getType(),
        mine,
        membership.getShirtNumber(),
        membership.getTeam().getSeason().getName());
  }
}
