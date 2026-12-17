package com.loschicharros.api.callups;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.matches.Match;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.teams.Team;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Convocatoria de una persona a un partido (H44): con qué equipo del club se la convoca, la fecha
 * límite para responder y su respuesta (H45). Quitarla de la lista borra la fila.
 */
@Entity
@Table(name = "call_ups")
public class CallUp extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "match_id", nullable = false, updatable = false)
  private Match match;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "team_id", nullable = false)
  private Team team;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "person_id", nullable = false, updatable = false)
  private Person person;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private CallUpResponseValue response = CallUpResponseValue.PENDING;

  @Column(length = 200)
  private String comment;

  @Column(name = "respond_by", nullable = false)
  private Instant respondBy;

  @Column(name = "responded_at")
  private Instant respondedAt;

  /** Cuenta que respondió: el jugador o uno de sus tutores. */
  @Column(name = "responded_by")
  private Long respondedBy;

  protected CallUp() {}

  CallUp(Match match, Team team, Person person, Instant respondBy) {
    this.match = match;
    this.team = team;
    this.person = person;
    this.respondBy = respondBy;
  }

  /** Cambia la fecha límite: la comparten todos los convocados del partido. */
  void changeRespondBy(Instant respondBy) {
    this.respondBy = respondBy;
  }

  /** Guarda la respuesta de quien responde (H45). */
  void answer(CallUpResponseValue response, String comment, Long userId, Instant now) {
    this.response = response;
    this.comment = comment;
    this.respondedBy = userId;
    this.respondedAt = now;
  }

  /** Si aún se puede responder: no ha pasado la fecha límite. */
  public boolean isOpenAt(Instant now) {
    return now.isBefore(respondBy);
  }

  public Long getId() {
    return id;
  }

  public Match getMatch() {
    return match;
  }

  public Team getTeam() {
    return team;
  }

  public Person getPerson() {
    return person;
  }

  public CallUpResponseValue getResponse() {
    return response;
  }

  public String getComment() {
    return comment;
  }

  public Instant getRespondBy() {
    return respondBy;
  }

  public Instant getRespondedAt() {
    return respondedAt;
  }

  public Long getRespondedBy() {
    return respondedBy;
  }
}
