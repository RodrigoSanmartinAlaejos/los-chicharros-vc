package com.loschicharros.api.announcements;

import com.loschicharros.api.common.audit.Auditable;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.users.User;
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
 * Aviso (H34): al club, a un equipo o a una persona, en texto plano. No se edita: se publica o se
 * borra (de verdad). Guarda la firma con la que se publicó.
 */
@Entity
@Table(name = "announcements")
public class Announcement extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "author_id", nullable = false, updatable = false)
  private User author;

  @Column(name = "author_name", nullable = false, length = 60, updatable = false)
  private String authorName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30, updatable = false)
  private Audience audience;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "team_id", updatable = false)
  private Team team;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "recipient_id", updatable = false)
  private Person recipient;

  @Column(nullable = false, length = 150, updatable = false)
  private String title;

  @Column(nullable = false, columnDefinition = "TEXT", updatable = false)
  private String body;

  @Column(name = "published_at", nullable = false, updatable = false)
  private Instant publishedAt;

  protected Announcement() {}

  Announcement(
      User author,
      String authorName,
      Audience audience,
      Team team,
      Person recipient,
      String title,
      String body,
      Instant publishedAt) {
    this.author = author;
    this.authorName = authorName;
    this.audience = audience;
    this.team = team;
    this.recipient = recipient;
    this.title = title;
    this.body = body;
    this.publishedAt = publishedAt;
  }

  public Long getId() {
    return id;
  }

  public User getAuthor() {
    return author;
  }

  public String getAuthorName() {
    return authorName;
  }

  public Audience getAudience() {
    return audience;
  }

  public Team getTeam() {
    return team;
  }

  public Person getRecipient() {
    return recipient;
  }

  public String getTitle() {
    return title;
  }

  public String getBody() {
    return body;
  }

  public Instant getPublishedAt() {
    return publishedAt;
  }
}
