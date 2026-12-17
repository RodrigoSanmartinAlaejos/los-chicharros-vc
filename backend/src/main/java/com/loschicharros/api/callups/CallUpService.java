package com.loschicharros.api.callups;

import com.loschicharros.api.callups.dto.CallUpCandidate;
import com.loschicharros.api.callups.dto.CallUpEntry;
import com.loschicharros.api.callups.dto.CallUpSetRequest;
import com.loschicharros.api.callups.dto.CallUpSheet;
import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.persistence.LikePatterns;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.matches.Match;
import com.loschicharros.api.matches.MatchChangedEvent;
import com.loschicharros.api.matches.MatchStatus;
import com.loschicharros.api.people.GuardianshipService;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.GuardianContact;
import com.loschicharros.api.people.dto.PersonResponse;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.teams.Coaching;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.teams.TeamDeletingEvent;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.teams.dto.TeamSummary;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Convocatorias (H44): los jugadores que se pueden convocar, la convocatoria de un partido y
 * convocar o cambiar la lista. La convoca el entrenador de uno de los equipos del club que juegan
 * el partido, la coordinación o la administración, hasta que empieza el partido.
 */
@Service
@Transactional(readOnly = true)
public class CallUpService {

  private static final String MATCH = "partido";
  private static final int MAX_SEARCH_RESULTS = 20;
  private static final String[] MANAGERS = {Roles.COORDINATOR, Roles.ADMIN};

  private final CallUpRepository callUps;
  private final GuardianshipService guardianships;
  private final Coaching coaching;
  private final EntityManager entityManager;

  CallUpService(
      CallUpRepository callUps,
      GuardianshipService guardianships,
      Coaching coaching,
      EntityManager entityManager) {
    this.callUps = callUps;
    this.guardianships = guardianships;
    this.coaching = coaching;
    this.entityManager = entityManager;
  }

  /**
   * Jugadores que se pueden convocar: sin {@code search}, la plantilla del equipo que convoca; con
   * {@code search}, como mucho 20 jugadores de otros equipos del club de la temporada, por nombre o
   * apellidos. Quien juega en varios equipos sale una vez, con el primero.
   *
   * @throws ResourceNotFoundException si el partido no existe
   * @throws AccessDeniedException si es entrenador y no entrena al equipo
   * @throws InvalidFieldException si el equipo no es uno de los del club del partido
   */
  public List<CallUpCandidate> candidates(Long matchId, Long teamId, String search) {
    var match = match(matchId);
    var team = clubTeam(match, teamId);
    if (search == null || search.isBlank()) {
      return callUps.findPlayers(team.getId(), MembershipType.PLAYER).stream()
          .map(membership -> CallUpCandidate.from(membership, true))
          .toList();
    }
    var seen = new HashSet<Long>();
    return callUps
        .searchOtherPlayers(
            team.getSeason().getId(),
            team.getId(),
            MembershipType.PLAYER,
            LikePatterns.contains(search),
            PageRequest.of(0, MAX_SEARCH_RESULTS * 3))
        .stream()
        .filter(membership -> seen.add(membership.getPerson().getId()))
        .limit(MAX_SEARCH_RESULTS)
        .map(membership -> CallUpCandidate.from(membership, false))
        .toList();
  }

  /**
   * Convocatoria de un partido, con las respuestas y el contacto de cada convocado (H44, H46).
   *
   * @throws ResourceNotFoundException si el partido no existe
   * @throws AccessDeniedException si es entrenador y no entrena a ninguno de los dos equipos
   */
  public CallUpSheet sheet(Long matchId) {
    var match = match(matchId);
    coaching.requireAnyTeam(teamIds(match), MANAGERS);
    return sheetOf(match, callUps.findByMatch(matchId));
  }

  /**
   * Convoca o cambia la convocatoria (H44): sustituye la lista y la fecha límite. Los que siguen
   * conservan su respuesta; los que se quitan pierden la suya. Si cambia el equipo con el que se
   * convoca, la lista se rehace entera.
   *
   * @throws ResourceNotFoundException si el partido no existe
   * @throws AccessDeniedException si es entrenador y no entrena al equipo que convoca
   * @throws InvalidFieldException si el equipo no es del club o no juega el partido, la fecha
   *     límite no está entre ahora y el inicio del partido, o alguien no es jugador del club en la
   *     temporada
   * @throws ConflictException si el partido ya empezó, o está aplazado o cancelado
   */
  @Transactional
  public CallUpSheet set(Long matchId, CallUpSetRequest request) {
    var match = match(matchId);
    var team = clubTeam(match, request.teamId());
    var now = Instant.now();
    if (match.getStatus() == MatchStatus.POSTPONED || match.getStatus() == MatchStatus.CANCELLED) {
      throw new ConflictException("Un partido aplazado o cancelado no se convoca");
    }
    if (match.getStatus() != MatchStatus.SCHEDULED || !match.getStartsAt().isAfter(now)) {
      throw new ConflictException("Este partido ya empezó: la convocatoria no se puede cambiar");
    }
    if (!request.respondBy().isAfter(now)) {
      throw new InvalidFieldException("respondBy", "La fecha límite ya ha pasado");
    }
    if (!request.respondBy().isBefore(match.getStartsAt())) {
      throw new InvalidFieldException(
          "respondBy", "La fecha límite tiene que ser anterior al partido");
    }
    var people = players(team, request.personIds());

    var existing = callUps.findByMatch(matchId);
    var kept = new LinkedHashMap<Long, CallUp>();
    for (var callUp : existing) {
      if (callUp.getTeam().getId().equals(team.getId())
          && people.containsKey(callUp.getPerson().getId())) {
        kept.put(callUp.getPerson().getId(), callUp);
      } else {
        callUps.delete(callUp);
      }
    }
    callUps.flush();
    var result = new ArrayList<CallUp>();
    for (var person : people.values()) {
      var callUp = kept.get(person.getId());
      if (callUp == null) {
        callUp = callUps.save(new CallUp(match, team, person, request.respondBy()));
      } else {
        callUp.changeRespondBy(request.respondBy());
      }
      result.add(callUp);
    }
    callUps.flush();
    return sheetOf(match, result);
  }

  /** Si el partido se adelanta o cambia de equipos, ajusta su convocatoria (H44). */
  @EventListener
  @Transactional
  public void onMatchChanged(MatchChangedEvent event) {
    callUps.clampRespondBy(event.matchId(), event.startsAt());
    callUps.deleteOfOtherTeams(event.matchId(), List.of(event.homeTeamId(), event.awayTeamId()));
  }

  /** Al borrar un equipo, se van las convocatorias que se hicieron con él. */
  @EventListener
  @Transactional
  public void onTeamDeleting(TeamDeletingEvent event) {
    callUps.deleteByTeam(event.teamId());
  }

  private Match match(Long id) {
    var match = entityManager.find(Match.class, id);
    if (match == null) {
      throw new ResourceNotFoundException(MATCH, id);
    }
    return match;
  }

  private static List<Long> teamIds(Match match) {
    return List.of(match.getHomeTeam().getId(), match.getAwayTeam().getId());
  }

  /**
   * El equipo con el que se convoca: el entrenador tiene que entrenar a uno de los dos equipos (si
   * no, 403), el equipo tiene que ser del club y jugar el partido (400) y, si es entrenador, ser el
   * suyo (403).
   */
  private Team clubTeam(Match match, Long teamId) {
    coaching.requireAnyTeam(teamIds(match), MANAGERS);
    var team =
        Stream.of(match.getHomeTeam(), match.getAwayTeam())
            .filter(one -> one.getId().equals(teamId) && one.isOwnClub())
            .findFirst()
            .orElseThrow(() ->
                new InvalidFieldException(
                    "teamId", "Elige el equipo del club que juega este partido"));
    coaching.requireTeam(team.getId(), MANAGERS);
    return team;
  }

  /**
   * Las personas de la lista, en su orden, si todas son jugadores de un equipo del club de la
   * temporada.
   */
  private Map<Long, Person> players(Team team, List<Long> personIds) {
    var memberships =
        callUps.findClubPlayers(team.getSeason().getId(), MembershipType.PLAYER, personIds).stream()
            .collect(
                Collectors.toMap(
                    m -> m.getPerson().getId(), TeamMembership::getPerson, (a, b) -> a));
    var people = new LinkedHashMap<Long, Person>();
    for (var i = 0; i < personIds.size(); i++) {
      var id = personIds.get(i);
      var person = memberships.get(id);
      if (person == null) {
        throw new InvalidFieldException(
            "personIds[" + i + "]", "No es jugador de ningún equipo del club esta temporada");
      }
      if (people.put(id, person) != null) {
        throw new InvalidFieldException("personIds[" + i + "]", "Está repetido en la lista");
      }
    }
    return people;
  }

  private CallUpSheet sheetOf(Match match, List<CallUp> list) {
    if (list.isEmpty()) {
      return new CallUpSheet(match.getId(), null, null, 0, 0, 0, List.of());
    }
    var team = list.getFirst().getTeam();
    var personIds = list.stream().map(c -> c.getPerson().getId()).toList();
    var memberships =
        callUps.findClubPlayers(team.getSeason().getId(), MembershipType.PLAYER, personIds);
    var inRoster =
        memberships.stream()
            .filter(m -> m.getTeam().getId().equals(team.getId()))
            .collect(
                Collectors.toMap(m -> m.getPerson().getId(), Function.identity(), (a, b) -> a));
    var origin =
        memberships.stream()
            .filter(m -> !m.getTeam().getId().equals(team.getId()))
            .sorted(Comparator.comparing(m -> m.getTeam().getId()))
            .collect(
                Collectors.toMap(m -> m.getPerson().getId(), Function.identity(), (a, b) -> a));
    var today = LocalDate.now(ClubTime.ZONE);
    var minors =
        list.stream()
            .map(CallUp::getPerson)
            .filter(p -> Boolean.FALSE.equals(p.isAdultOn(today)))
            .map(Person::getId)
            .toList();
    var contacts = guardianships.contactsOf(minors);
    var started = !match.getStartsAt().isAfter(Instant.now());

    var entries =
        list.stream()
            .map(callUp -> {
              var personId = callUp.getPerson().getId();
              var own = inRoster.get(personId);
              var other = own == null ? origin.get(personId) : null;
              var fromOtherTeam = own == null;
              // RNF-50: el teléfono de un convocado de otro equipo, solo hasta el inicio
              var hidePhones = fromOtherTeam && started;
              return new CallUpEntry(
                  callUp.getId(),
                  person(callUp.getPerson(), hidePhones),
                  fromOtherTeam,
                  other == null ? null : TeamSummary.from(other.getTeam()),
                  own != null
                      ? own.getShirtNumber()
                      : other != null ? other.getShirtNumber() : null,
                  callUp.getResponse(),
                  callUp.getComment(),
                  callUp.getRespondedAt(),
                  contacts.getOrDefault(personId, List.of()).stream()
                      .map(g ->
                          hidePhones
                              ? new GuardianContact(g.fullName(), g.relationship(), null)
                              : g)
                      .toList());
            })
            .sorted(
                Comparator.comparing(CallUpEntry::fromOtherTeam)
                    .thenComparing(
                        CallUpEntry::shirtNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(e -> e.person().firstName())
                    .thenComparing(e -> e.person().lastName()))
            .toList();
    return new CallUpSheet(
        match.getId(),
        TeamSummary.from(team),
        list.getFirst().getRespondBy(),
        count(list, CallUpResponseValue.ATTENDING),
        count(list, CallUpResponseValue.NOT_ATTENDING),
        count(list, CallUpResponseValue.PENDING),
        entries);
  }

  private static PersonResponse person(Person person, boolean hidePhone) {
    var response = PersonResponse.from(person);
    return hidePhone
        ? new PersonResponse(
            response.id(),
            response.firstName(),
            response.lastName(),
            response.birthDate(),
            null,
            response.photoUrl(),
            response.imageConsent())
        : response;
  }

  private static int count(List<CallUp> list, CallUpResponseValue value) {
    return (int) list.stream().filter(c -> c.getResponse() == value).count();
  }
}
