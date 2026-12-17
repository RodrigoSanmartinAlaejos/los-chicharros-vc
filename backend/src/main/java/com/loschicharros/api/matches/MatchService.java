package com.loschicharros.api.matches;

import com.loschicharros.api.audit.AuditAction;
import com.loschicharros.api.audit.AuditEntityType;
import com.loschicharros.api.audit.AuditLogService;
import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.competitions.CompetitionService;
import com.loschicharros.api.competitions.Matchday;
import com.loschicharros.api.matches.dto.ForfeitRequest;
import com.loschicharros.api.matches.dto.MatchPatchRequest;
import com.loschicharros.api.matches.dto.MatchRequest;
import com.loschicharros.api.matches.dto.MatchResponse;
import com.loschicharros.api.matches.dto.MatchResultRequest;
import com.loschicharros.api.matches.dto.MatchResultSnapshot;
import com.loschicharros.api.matches.dto.MatchdayWithMatches;
import com.loschicharros.api.matches.dto.SetScore;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.standings.StandingService;
import com.loschicharros.api.teams.Coaching;
import com.loschicharros.api.teams.Team;
import com.loschicharros.api.venues.Venue;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calendario: alta, edición, aplazamiento, cancelación, consulta y borrado de partidos (H19), y su
 * resultado set a set (H38). Desde H39, cada cambio recalcula la clasificación de su competición en
 * la misma transacción (RNF-45), y desde H38 cada cambio del resultado queda en el historial.
 */
@Service
@Transactional(readOnly = true)
public class MatchService {

  private static final String RESOURCE = "partido";
  private static final Set<String> SORTABLE = Set.of("startsAt");
  private static final Sort DEFAULT_SORT = Sort.by("startsAt", "id");
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  /** Estados que se ponen a mano; el resultado llega con {@link #enterResult} (H38). */
  private static final Set<MatchStatus> MANUAL_STATUSES =
      EnumSet.of(MatchStatus.SCHEDULED, MatchStatus.POSTPONED, MatchStatus.CANCELLED);

  private final MatchRepository matches;
  private final CompetitionService competitions;
  private final StandingService standings;
  private final EntityManager entityManager;
  private final Coaching coaching;
  private final AuditLogService auditLog;
  private final ApplicationEventPublisher events;

  public MatchService(
      MatchRepository matches,
      CompetitionService competitions,
      StandingService standings,
      EntityManager entityManager,
      Coaching coaching,
      AuditLogService auditLog,
      ApplicationEventPublisher events) {
    this.matches = matches;
    this.competitions = competitions;
    this.standings = standings;
    this.entityManager = entityManager;
    this.coaching = coaching;
    this.auditLog = auditLog;
    this.events = events;
  }

  /**
   * Página de partidos con los filtros que lleguen: equipo (de local o de visitante), pabellón,
   * días del club de {@code from} a {@code to} (incluidos), estados (cualquiera de ellos; sin
   * ninguno, todos) y si juega algún equipo del club ({@code ownClub}). Por defecto, por fecha y
   * hora.
   *
   * @throws InvalidFieldException si {@code to} es anterior a {@code from} o se pide ordenar por un
   *     campo que no es ordenable
   */
  public PageResponse<MatchResponse> search(
      Long teamId,
      Long venueId,
      LocalDate from,
      LocalDate to,
      List<MatchStatus> statuses,
      Boolean ownClub,
      Pageable pageable) {
    if (from != null && to != null && to.isBefore(from)) {
      throw new InvalidFieldException("to", "La fecha final no puede ser anterior a la inicial");
    }
    var page =
        matches.search(
            teamId,
            venueId,
            from == null ? null : ClubTime.startOf(from),
            to == null ? null : ClubTime.startOf(to.plusDays(1)),
            statuses == null || statuses.isEmpty()
                ? EnumSet.allOf(MatchStatus.class)
                : EnumSet.copyOf(statuses),
            ownClub,
            withDefaultSort(pageable));
    return PageResponse.from(page, MatchResponse::from);
  }

  /**
   * Un partido.
   *
   * @throws ResourceNotFoundException si no existe
   */
  public MatchResponse findById(Long id) {
    return MatchResponse.from(get(id));
  }

  /**
   * Jornadas de una competición, por número, cada una con sus partidos por fecha y hora.
   *
   * @throws ResourceNotFoundException si la competición no existe
   */
  public List<MatchdayWithMatches> matchdaysOf(Long competitionId) {
    var matchdays = competitions.matchdaysOf(competitionId);
    var byMatchday =
        matchdays.isEmpty()
            ? Map.<Long, List<MatchResponse>>of()
            : matches.findByMatchdays(matchdays.stream().map(Matchday::getId).toList()).stream()
                .collect(
                    Collectors.groupingBy(
                        match -> match.getMatchday().getId(),
                        Collectors.mapping(MatchResponse::from, Collectors.toList())));
    return matchdays.stream()
        .map(matchday ->
            MatchdayWithMatches.from(
                matchday, byMatchday.getOrDefault(matchday.getId(), List.of())))
        .toList();
  }

  /**
   * Crea un partido programado.
   *
   * @throws InvalidFieldException si la jornada, los equipos o el pabellón no existen, los equipos
   *     no son de la temporada y la categoría de la competición, son el mismo o la fecha cae fuera
   *     de la temporada
   * @throws ConflictException si alguno de los equipos ya juega en esa jornada
   */
  @Transactional
  public MatchResponse create(MatchRequest request) {
    var data = check(request, 0L);
    var match =
        matches.save(
            new Match(data.matchday(), data.home(), data.away(), data.venue(), request.startsAt()));
    standings.recalculate(competitionOf(match));
    return MatchResponse.from(match);
  }

  /**
   * Sustituye la jornada, los equipos, el pabellón y la hora de un partido; el estado y el marcador
   * no cambian.
   *
   * @throws ResourceNotFoundException si no existe
   * @throws InvalidFieldException en los mismos casos que al crearlo
   * @throws ConflictException si alguno de los equipos ya juega otro partido en esa jornada
   */
  @Transactional
  public MatchResponse update(Long id, MatchRequest request) {
    var match = get(id);
    var data = check(request, id);
    var before = competitionOf(match);
    match.update(data.matchday(), data.home(), data.away(), data.venue(), request.startsAt());
    events.publishEvent(MatchChangedEvent.of(match));
    standings.recalculate(before);
    if (!before.equals(competitionOf(match))) {
      standings.recalculate(competitionOf(match));
    }
    return MatchResponse.from(match);
  }

  /**
   * Aplaza, cancela o vuelve a programar un partido, y cambia su hora si llega. Si el partido tenía
   * resultado, lo pierde (marcador y sets) y queda anotado en el historial como corrección
   * (RNF-45).
   *
   * @throws ResourceNotFoundException si no existe
   * @throws InvalidFieldException si el estado no se puede poner a mano o si la nueva hora cae
   *     fuera de la temporada
   */
  @Transactional
  public MatchResponse change(Long id, MatchPatchRequest request) {
    var match = get(id);
    if (request.status() != null) {
      if (!MANUAL_STATUSES.contains(request.status())) {
        throw new InvalidFieldException(
            "status",
            "Un partido solo se puede programar, aplazar o cancelar desde aquí; el resultado se"
                + " registra aparte");
      }
      var before = match.hasResult() ? MatchResultSnapshot.of(match) : null;
      match.changeStatus(request.status());
      standings.recalculate(competitionOf(match));
      if (before != null) {
        auditLog.record(
            AuditEntityType.MATCH,
            match.getId(),
            AuditAction.RESULT_CORRECTED,
            before,
            MatchResultSnapshot.of(match));
      }
    }
    if (request.startsAt() != null) {
      checkSeason(match.getMatchday(), request.startsAt());
      match.reschedule(request.startsAt());
      events.publishEvent(MatchChangedEvent.of(match));
    }
    return MatchResponse.from(match);
  }

  /**
   * Registra o corrige el resultado de un partido con los puntos de cada set (H38, H40): el
   * marcador sale de los sets, el partido queda finalizado, se recalcula la clasificación y se
   * anota en el historial, todo en la misma transacción (RNF-45). En un partido entre dos rivales
   * basta el marcador y los sets son opcionales (H42); si juega un equipo del club, los sets son
   * obligatorios. El entrenador solo puede la primera vez y en los partidos de sus equipos;
   * corregir un resultado ya puesto, también una incomparecencia, es de la coordinación y la
   * administración: queda {@code RESULT_CORRECTED} con el antes y el después. Si el resultado nuevo
   * es igual al que hay, no cambia nada ni se anota.
   *
   * @throws ResourceNotFoundException si no existe
   * @throws AccessDeniedException si es entrenador y no entrena a ninguno de los dos equipos, o el
   *     partido ya tiene resultado (solo la coordinación lo corrige)
   * @throws ConflictException si el partido está aplazado o cancelado
   * @throws InvalidFieldException si el partido aún no ha empezado, faltan los sets (o el marcador,
   *     entre rivales), un set es imposible o el marcador no coincide con los sets
   */
  @Transactional
  public MatchResponse enterResult(Long id, MatchResultRequest request) {
    var match = get(id);
    coaching.requireAnyTeam(
        List.of(match.getHomeTeam().getId(), match.getAwayTeam().getId()),
        Roles.COORDINATOR,
        Roles.ADMIN);
    var correction = match.hasResult();
    if (correction && !Coaching.hasAny(Roles.COORDINATOR, Roles.ADMIN)) {
      throw new AccessDeniedException("Solo la coordinación puede corregir un resultado");
    }
    if (match.getStatus() == MatchStatus.POSTPONED || match.getStatus() == MatchStatus.CANCELLED) {
      throw new ConflictException(
          "Un partido aplazado o cancelado no tiene resultado: vuelve a programarlo antes");
    }
    if (match.getStartsAt().isAfter(Instant.now())) {
      throw new InvalidFieldException(
          "sets", "El partido todavía no ha empezado: no puede tener resultado");
    }
    var withSets = request.sets() != null && !request.sets().isEmpty();
    var rivals = !match.getHomeTeam().isOwnClub() && !match.getAwayTeam().isOwnClub();
    var score =
        withSets || !rivals
            ? SetRules.check(request.sets())
            : SetRules.checkScore(request.homeSets(), request.awaySets());
    if (withSets
        && ((request.homeSets() != null && request.homeSets() != score.homeSets())
            || (request.awaySets() != null && request.awaySets() != score.awaySets()))) {
      throw new InvalidFieldException(
          "homeSets",
          "El marcador no coincide con los sets: sale "
              + score.homeSets()
              + "-"
              + score.awaySets());
    }
    var newSets =
        withSets
            ? request.sets().stream()
                .map(set -> new MatchSet(set.number(), set.homePoints(), set.awayPoints()))
                .toList()
            : List.<MatchSet>of();
    var before = correction ? MatchResultSnapshot.of(match) : null;
    var after =
        new MatchResultSnapshot(
            MatchStatus.FINISHED,
            score.homeSets(),
            score.awaySets(),
            newSets.stream().map(SetScore::from).toList(),
            null);
    if (after.equals(before)) {
      // El mismo resultado que había: nada que recalcular ni que anotar
      return MatchResponse.from(match);
    }
    match.finish(score.homeSets(), score.awaySets(), newSets);
    matches.flush();
    standings.recalculate(competitionOf(match));
    auditLog.record(
        AuditEntityType.MATCH,
        match.getId(),
        correction ? AuditAction.RESULT_CORRECTED : AuditAction.RESULT_ENTERED,
        before,
        after);
    return MatchResponse.from(match);
  }

  /**
   * Registra una incomparecencia (H41): el partido queda {@code FORFEITED}, 3-0 y 25-0 en cada set
   * para el equipo que se presentó, y la clasificación resta la sanción de la competición al otro.
   * Sustituye el resultado que hubiera, que queda en el historial; todo en la misma transacción
   * (RNF-45).
   *
   * @throws ResourceNotFoundException si no existe
   * @throws InvalidFieldException si el equipo no juega el partido o el partido no ha empezado
   * @throws ConflictException si el partido está aplazado o cancelado
   */
  @Transactional
  public MatchResponse forfeit(Long id, ForfeitRequest request) {
    var match = get(id);
    var forfeited =
        Stream.of(match.getHomeTeam(), match.getAwayTeam())
            .filter(team -> team.getId().equals(request.forfeitedTeamId()))
            .findFirst()
            .orElseThrow(() ->
                new InvalidFieldException(
                    "forfeitedTeamId", "Elige el equipo local o el visitante de este partido"));
    if (match.getStatus() == MatchStatus.POSTPONED || match.getStatus() == MatchStatus.CANCELLED) {
      throw new ConflictException(
          "Un partido aplazado o cancelado no tiene resultado: vuelve a programarlo antes");
    }
    if (match.getStartsAt().isAfter(Instant.now())) {
      throw new InvalidFieldException(
          "forfeitedTeamId", "El partido todavía no ha empezado: no puede tener resultado");
    }
    var before = match.hasResult() ? MatchResultSnapshot.of(match) : null;
    match.forfeit(forfeited);
    matches.flush();
    standings.recalculate(competitionOf(match));
    auditLog.record(
        AuditEntityType.MATCH,
        match.getId(),
        AuditAction.FORFEIT_RECORDED,
        before,
        MatchResultSnapshot.of(match));
    return MatchResponse.from(match);
  }

  /**
   * Borra un partido.
   *
   * @throws ResourceNotFoundException si no existe
   */
  @Transactional
  public void delete(Long id) {
    var match = get(id);
    var competition = competitionOf(match);
    matches.delete(match);
    standings.recalculate(competition);
  }

  private static Long competitionOf(Match match) {
    return match.getMatchday().getCompetition().getId();
  }

  private Match get(Long id) {
    return matches.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
  }

  private record Checked(Matchday matchday, Team home, Team away, Venue venue) {}

  /** Comprueba los datos de un partido; {@code id} es 0 al crearlo. */
  private Checked check(MatchRequest request, Long id) {
    var matchday = find(Matchday.class, request.matchdayId(), "matchdayId", "la jornada");
    var home = find(Team.class, request.homeTeamId(), "homeTeamId", "el equipo");
    var away = find(Team.class, request.awayTeamId(), "awayTeamId", "el equipo");
    var venue =
        request.venueId() == null
            ? null
            : find(Venue.class, request.venueId(), "venueId", "la instalación");
    if (home.getId().equals(away.getId())) {
      throw new InvalidFieldException(
          "awayTeamId", "El visitante tiene que ser un equipo distinto del local");
    }
    var competition = matchday.getCompetition();
    for (var team : List.of(home, away)) {
      if (!team.getSeason().getId().equals(competition.getSeason().getId())
          || !team.getCategory().getId().equals(competition.getCategory().getId())) {
        throw new InvalidFieldException(
            team == home ? "homeTeamId" : "awayTeamId",
            team.getName() + " no es de la categoría y la temporada de " + competition.getName());
      }
    }
    checkSeason(matchday, request.startsAt());
    var busy =
        matches.findInMatchday(matchday.getId(), List.of(home.getId(), away.getId()), id).stream()
            .flatMap(match -> Stream.of(match.getHomeTeam(), match.getAwayTeam()))
            .filter(team -> team.getId().equals(home.getId()) || team.getId().equals(away.getId()))
            .map(Team::getName)
            .filter(Objects::nonNull)
            .findFirst();
    if (busy.isPresent()) {
      throw new ConflictException(
          busy.get() + " ya juega otro partido en la jornada " + matchday.getNumber());
    }
    return new Checked(matchday, home, away, venue);
  }

  /** El partido tiene que jugarse dentro de la temporada de su competición (en días del club). */
  private static void checkSeason(Matchday matchday, Instant startsAt) {
    var season = matchday.getCompetition().getSeason();
    var day = ClubTime.dayOf(startsAt);
    if (day.isBefore(season.getStartDate()) || day.isAfter(season.getEndDate())) {
      throw new InvalidFieldException(
          "startsAt",
          "La fecha tiene que estar dentro de la temporada "
              + season.getName()
              + " (del "
              + DAY.format(season.getStartDate())
              + " al "
              + DAY.format(season.getEndDate())
              + ")");
    }
  }

  private <T> T find(Class<T> type, Long id, String field, String what) {
    var entity = entityManager.find(type, id);
    if (entity == null) {
      throw new InvalidFieldException(field, "No existe " + what + " con id " + id);
    }
    return entity;
  }

  /** Añade el orden por defecto como desempate y rechaza los campos que no se pueden ordenar. */
  private static Pageable withDefaultSort(Pageable pageable) {
    for (var order : pageable.getSort()) {
      if (!SORTABLE.contains(order.getProperty())) {
        throw new InvalidFieldException("sort", "No se puede ordenar por " + order.getProperty());
      }
    }
    return PageRequest.of(
        pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort().and(DEFAULT_SORT));
  }
}
