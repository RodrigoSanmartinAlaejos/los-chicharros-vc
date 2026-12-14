package com.loschicharros.api.trainings;

import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.security.Roles;
import com.loschicharros.api.teams.Coaching;
import com.loschicharros.api.teams.MembershipType;
import com.loschicharros.api.teams.TeamMembership;
import com.loschicharros.api.trainings.dto.AttendanceEntry;
import com.loschicharros.api.trainings.dto.AttendanceEntryRequest;
import com.loschicharros.api.trainings.dto.AttendanceSheet;
import com.loschicharros.api.trainings.dto.TrainingSessionResponse;
import java.time.Clock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pase de lista de los entrenamientos (H49). El entrenador del equipo, la coordinación o la
 * administración marcan quién de la plantilla vino y, si faltó, un motivo opcional. Se pasa desde
 * el día del entrenamiento (hora de Canarias) y se puede corregir después; un entrenamiento
 * cancelado no tiene lista. Quien no está en la lista (entró en la plantilla después) no tiene fila
 * y no cuenta para la asistencia.
 */
@Service
@Transactional(readOnly = true)
public class AttendanceService {

  private static final String SESSION = "entrenamiento";
  private static final String[] MANAGERS = {Roles.COORDINATOR, Roles.ADMIN};
  private static final int MAX_REASON = 100;

  private final TrainingSessionRepository sessions;
  private final AttendanceRepository attendances;
  private final Coaching coaching;
  private final Clock clock;

  @Autowired
  AttendanceService(
      TrainingSessionRepository sessions, AttendanceRepository attendances, Coaching coaching) {
    this(sessions, attendances, coaching, Clock.systemUTC());
  }

  AttendanceService(
      TrainingSessionRepository sessions,
      AttendanceRepository attendances,
      Coaching coaching,
      Clock clock) {
    this.sessions = sessions;
    this.attendances = attendances;
    this.coaching = coaching;
    this.clock = clock;
  }

  /**
   * La lista de un entrenamiento: la plantilla actual, por dorsal, con su asistencia o sin marcar.
   *
   * @throws ResourceNotFoundException si el entrenamiento no existe
   * @throws org.springframework.security.access.AccessDeniedException si es entrenador y no entrena
   *     al equipo
   */
  public AttendanceSheet sheet(Long sessionId) {
    var session = session(sessionId);
    return sheetOf(session, players(session), attendances.findBySession(sessionId));
  }

  /**
   * Pasa o corrige la lista: sustituye todas las filas del entrenamiento. La primera vez queda
   * anotado cuándo se pasó.
   *
   * @throws ResourceNotFoundException si el entrenamiento no existe
   * @throws ConflictException si está cancelado o aún no ha llegado su día
   * @throws InvalidFieldException si la lista está vacía, alguien no es jugador de la plantilla o
   *     se repite, falta si vino, o el motivo sobra o es demasiado largo
   */
  @Transactional
  public AttendanceSheet take(Long sessionId, List<AttendanceEntryRequest> request) {
    var session = session(sessionId);
    if (session.isCancelled()) {
      throw new ConflictException("Este entrenamiento está cancelado: no se pasa lista");
    }
    var now = clock.instant();
    if (ClubTime.dayOf(now).isBefore(ClubTime.dayOf(session.getStartsAt()))) {
      throw new ConflictException(
          "Aún no es el día de este entrenamiento: no se puede pasar lista");
    }
    var players = players(session);
    var roster =
        players.stream().collect(Collectors.toMap(m -> m.getPerson().getId(), Function.identity()));
    if (request == null || request.isEmpty()) {
      throw new InvalidFieldException("attendance", "Marca al menos a un jugador");
    }

    var existing =
        attendances.findBySession(sessionId).stream()
            .collect(Collectors.toMap(a -> a.getPerson().getId(), Function.identity()));
    var seen = new HashSet<Long>();
    var result = new HashMap<Long, Attendance>();
    for (var i = 0; i < request.size(); i++) {
      var entry = request.get(i);
      var field = "[" + i + "]";
      if (entry == null || entry.personId() == null) {
        throw new InvalidFieldException(field + ".personId", "Falta el jugador");
      }
      var membership = roster.get(entry.personId());
      if (membership == null) {
        throw new InvalidFieldException(
            field + ".personId", "No es jugador de la plantilla de este equipo");
      }
      if (!seen.add(entry.personId())) {
        throw new InvalidFieldException(field + ".personId", "Está repetido en la lista");
      }
      if (entry.present() == null) {
        throw new InvalidFieldException(field + ".present", "Indica si asistió o no");
      }
      var reason = entry.absenceReason() == null ? null : entry.absenceReason().strip();
      if (reason != null && reason.isEmpty()) {
        reason = null;
      }
      if (reason != null && entry.present()) {
        throw new InvalidFieldException(
            field + ".absenceReason", "El motivo solo se pone si no asistió");
      }
      if (reason != null && reason.length() > MAX_REASON) {
        throw new InvalidFieldException(
            field + ".absenceReason", "Como mucho " + MAX_REASON + " caracteres");
      }
      var attendance = existing.remove(entry.personId());
      if (attendance == null) {
        attendance = new Attendance(session, membership.getPerson(), entry.present(), reason);
      } else {
        attendance.mark(entry.present(), reason);
      }
      result.put(entry.personId(), attendance);
    }
    attendances.deleteAll(existing.values());
    attendances.flush();
    var saved = attendances.saveAll(result.values());
    session.markAttendanceTaken(now);
    sessions.flush();
    return sheetOf(session, players, saved);
  }

  private TrainingSession session(Long sessionId) {
    var session =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new ResourceNotFoundException(SESSION, sessionId));
    coaching.requireTeam(session.getTeam().getId(), MANAGERS);
    return session;
  }

  private List<TeamMembership> players(TrainingSession session) {
    return attendances.findPlayers(session.getTeam().getId(), MembershipType.PLAYER);
  }

  private static AttendanceSheet sheetOf(
      TrainingSession session, List<TeamMembership> players, List<Attendance> rows) {
    var byPerson =
        rows.stream().collect(Collectors.toMap(a -> a.getPerson().getId(), Function.identity()));
    var entries =
        players.stream()
            .map(membership -> {
              var attendance = byPerson.get(membership.getPerson().getId());
              return new AttendanceEntry(
                  PublicPerson.from(membership.getPerson()),
                  membership.getShirtNumber(),
                  attendance == null ? null : attendance.isPresent(),
                  attendance == null ? null : attendance.getAbsenceReason());
            })
            .toList();
    return new AttendanceSheet(TrainingSessionResponse.from(session), entries);
  }
}
