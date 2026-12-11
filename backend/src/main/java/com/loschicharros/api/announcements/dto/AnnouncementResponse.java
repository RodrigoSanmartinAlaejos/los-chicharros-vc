package com.loschicharros.api.announcements.dto;

import com.loschicharros.api.announcements.Announcement;
import com.loschicharros.api.announcements.Audience;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.dto.TeamSummary;
import java.time.Instant;

/**
 * Aviso (contrato OpenAPI, {@code AnnouncementResponse}). {@code author} es la firma: el nombre
 * corto del entrenador o el área del panel. {@code forPerson} solo sale en {@code
 * /me/announcements} (H35).
 */
public record AnnouncementResponse(
    Long id,
    Audience audience,
    TeamSummary team,
    PublicPerson recipient,
    String title,
    String body,
    String author,
    Instant publishedAt,
    PublicPerson forPerson) {

  public static AnnouncementResponse from(Announcement announcement) {
    return from(announcement, null);
  }

  public static AnnouncementResponse from(Announcement announcement, PublicPerson forPerson) {
    return new AnnouncementResponse(
        announcement.getId(),
        announcement.getAudience(),
        announcement.getTeam() == null ? null : TeamSummary.from(announcement.getTeam()),
        announcement.getRecipient() == null ? null : PublicPerson.from(announcement.getRecipient()),
        announcement.getTitle(),
        announcement.getBody(),
        announcement.getAuthorName(),
        announcement.getPublishedAt(),
        forPerson);
  }
}
