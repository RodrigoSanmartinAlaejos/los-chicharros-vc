package com.loschicharros.api.me.dto;

import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.util.List;

/**
 * Un equipo de un menor a mi cargo en la temporada activa (contrato OpenAPI, {@code DependantTeam};
 * H32): con su dorsal, su posición y quién lo entrena.
 */
public record DependantTeam(
    TeamSummary team,
    MembershipType type,
    Integer shirtNumber,
    String position,
    List<PublicPerson> coaches) {

  public static DependantTeam from(TeamMembership membership, List<PublicPerson> coaches) {
    return new DependantTeam(
        TeamSummary.from(membership.getTeam()),
        membership.getType(),
        membership.getShirtNumber(),
        membership.getPosition(),
        coaches);
  }
}
