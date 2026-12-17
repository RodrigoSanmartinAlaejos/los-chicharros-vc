package com.loschicharros.api.callups.dto;

import com.loschicharros.api.callups.CallUp;
import com.loschicharros.api.callups.CallUpResponseValue;
import com.loschicharros.api.matches.dto.MatchResponse;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.time.Instant;

/**
 * Una convocatoria mía o de un menor a mi cargo (contrato OpenAPI, {@code MyCallUp}; H45).
 *
 * @param mine {@code true} si me convocan a mí; {@code false} si es a un menor a mi cargo
 * @param open {@code true} mientras no ha pasado la fecha límite
 */
public record MyCallUp(
    Long id,
    MatchResponse match,
    TeamSummary team,
    PublicPerson person,
    boolean mine,
    CallUpResponseValue response,
    String comment,
    Instant respondBy,
    Instant respondedAt,
    boolean open) {

  public static MyCallUp from(CallUp callUp, boolean mine, Instant now) {
    return new MyCallUp(
        callUp.getId(),
        MatchResponse.from(callUp.getMatch()),
        TeamSummary.from(callUp.getTeam()),
        PublicPerson.from(callUp.getPerson()),
        mine,
        callUp.getResponse(),
        callUp.getComment(),
        callUp.getRespondBy(),
        callUp.getRespondedAt(),
        callUp.isOpenAt(now));
  }
}
