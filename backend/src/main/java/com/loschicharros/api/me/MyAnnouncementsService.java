package com.loschicharros.api.me;

import com.loschicharros.api.announcements.Announcement;
import com.loschicharros.api.announcements.Audience;
import com.loschicharros.api.announcements.dto.AnnouncementResponse;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mis avisos (H35): los del club, los de los equipos de la temporada activa donde juego o entreno
 * yo o un menor a mi cargo, y los dirigidos a mí o a uno de mis menores. Si me llega por un menor y
 * no por mí, lleva {@code forPerson} con ese menor.
 */
@Service
@Transactional(readOnly = true)
public class MyAnnouncementsService {

  /** Id que no existe, para que un {@code IN} nunca vaya vacío. */
  private static final long NONE = -1L;

  private final UserRepository users;
  private final EntityManager entityManager;

  MyAnnouncementsService(UserRepository users, EntityManager entityManager) {
    this.users = users;
    this.entityManager = entityManager;
  }

  /**
   * Mis avisos, del más reciente al más antiguo.
   *
   * @param userId cuenta de la sesión
   * @param pageable página y tamaño (el orden es siempre por fecha)
   * @return una cuenta sin persona solo recibe los del club
   */
  public PageResponse<AnnouncementResponse> mine(long userId, Pageable pageable) {
    var me = users.findById(userId).map(User::getPerson).orElse(null);
    var minors = new ArrayList<Person>();
    Map<Long, Person> minorOfTeam = new HashMap<>();
    Set<Long> myTeams = new HashSet<>();
    if (me != null) {
      minors.addAll(
          entityManager
              .createQuery(
                  "SELECT g.minor FROM Guardianship g WHERE g.guardian.id = :me"
                      + " AND g.minor.deletedAt IS NULL ORDER BY g.minor.firstName, g.minor.id",
                  Person.class)
              .setParameter("me", me.getId())
              .getResultList());
      var people = new ArrayList<Long>(List.of(me.getId()));
      minors.forEach(minor -> people.add(minor.getId()));
      var memberships =
          entityManager
              .createQuery(
                  "SELECT m FROM TeamMembership m JOIN FETCH m.person p JOIN m.team t"
                      + " WHERE p.id IN :people AND t.season.active = TRUE",
                  TeamMembership.class)
              .setParameter("people", people)
              .getResultList();
      for (var membership : memberships) {
        var teamId = membership.getTeam().getId();
        if (membership.getPerson().getId().equals(me.getId())) {
          myTeams.add(teamId);
        } else {
          minorOfTeam.putIfAbsent(teamId, membership.getPerson());
        }
      }
    }
    var teamIds = new HashSet<Long>(myTeams);
    teamIds.addAll(minorOfTeam.keySet());
    teamIds.add(NONE);
    var recipients = new ArrayList<Long>(List.of(NONE));
    if (me != null) {
      recipients.add(me.getId());
    }
    minors.forEach(minor -> recipients.add(minor.getId()));

    var where = " WHERE a.audience = :club OR a.team.id IN :teams OR a.recipient.id IN :recipients";
    var total =
        entityManager
            .createQuery("SELECT COUNT(a) FROM Announcement a" + where, Long.class)
            .setParameter("club", Audience.CLUB)
            .setParameter("teams", teamIds)
            .setParameter("recipients", recipients)
            .getSingleResult();
    var page =
        entityManager
            .createQuery(
                "SELECT a FROM Announcement a LEFT JOIN FETCH a.team LEFT JOIN FETCH a.recipient"
                    + where
                    + " ORDER BY a.publishedAt DESC, a.id DESC",
                Announcement.class)
            .setParameter("club", Audience.CLUB)
            .setParameter("teams", teamIds)
            .setParameter("recipients", recipients)
            .setFirstResult((int) pageable.getOffset())
            .setMaxResults(pageable.getPageSize())
            .getResultList();
    var myId = me == null ? null : me.getId();
    var content =
        page.stream()
            .map(a -> AnnouncementResponse.from(a, forPerson(a, myId, myTeams, minorOfTeam)))
            .toList();
    return PageResponse.from(
        new PageImpl<>(
            content, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()), total),
        response -> response);
  }

  /** El menor por el que me llega, si no me llega por mí. */
  private static PublicPerson forPerson(
      Announcement announcement, Long me, Set<Long> myTeams, Map<Long, Person> minorOfTeam) {
    return switch (announcement.getAudience()) {
      case CLUB -> null;
      case TEAM -> {
        var teamId = announcement.getTeam().getId();
        yield myTeams.contains(teamId) || !minorOfTeam.containsKey(teamId)
            ? null
            : PublicPerson.from(minorOfTeam.get(teamId));
      }
      case PERSON ->
          announcement.getRecipient().getId().equals(me)
              ? null
              : PublicPerson.from(announcement.getRecipient());
    };
  }
}
