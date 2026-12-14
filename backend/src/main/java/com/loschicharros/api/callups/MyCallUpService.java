package com.loschicharros.api.callups;

import com.loschicharros.api.callups.dto.CallUpAnswerRequest;
import com.loschicharros.api.callups.dto.MyCallUp;
import com.loschicharros.api.common.error.ConflictException;
import com.loschicharros.api.common.error.InvalidFieldException;
import com.loschicharros.api.common.error.ResourceNotFoundException;
import com.loschicharros.api.common.time.ClubTime;
import com.loschicharros.api.matches.MatchStatus;
import com.loschicharros.api.users.User;
import com.loschicharros.api.users.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mis convocatorias y responderlas (H45): las de mi persona y las de los menores a mi cargo. Solo
 * responde el convocado o uno de sus tutores; cualquier otra convocatoria da 404, para no decir que
 * existe.
 */
@Service
@Transactional(readOnly = true)
public class MyCallUpService {

  private static final String CALL_UP = "convocatoria";
  private static final Locale SPANISH = Locale.forLanguageTag("es-ES");
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", SPANISH);
  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", SPANISH);

  /** Partidos que ya no se juegan: sus convocatorias no salen en «próximas». */
  private static final Set<MatchStatus> PLAYED =
      EnumSet.of(MatchStatus.FINISHED, MatchStatus.FORFEITED, MatchStatus.CANCELLED);

  private final CallUpRepository callUps;
  private final UserRepository users;
  private final EntityManager entityManager;

  MyCallUpService(CallUpRepository callUps, UserRepository users, EntityManager entityManager) {
    this.callUps = callUps;
    this.users = users;
    this.entityManager = entityManager;
  }

  /**
   * Mis convocatorias y las de mis menores, de la más próxima a la más lejana.
   *
   * @param status {@code pending}: sin responder y con plazo; {@code upcoming}: de partidos que no
   *     se han jugado; {@code all}: también las pasadas
   * @throws InvalidFieldException si {@code status} no es ninguno de los tres
   */
  public List<MyCallUp> mine(long userId, String status) {
    var filter = status == null ? "upcoming" : status;
    if (!Set.of("pending", "upcoming", "all").contains(filter)) {
      throw new InvalidFieldException("status", "Usa pending, upcoming o all");
    }
    var me = personOf(userId);
    if (me == null) {
      return List.of();
    }
    var now = Instant.now();
    var today = ClubTime.startOf(ClubTime.dayOf(now));
    return callUps.findOfPeople(people(me)).stream()
        .filter(c ->
            switch (filter) {
              case "pending" ->
                  c.getResponse() == CallUpResponseValue.PENDING
                      && c.isOpenAt(now)
                      && !PLAYED.contains(c.getMatch().getStatus());
              case "upcoming" ->
                  !PLAYED.contains(c.getMatch().getStatus())
                      && !c.getMatch().getStartsAt().isBefore(today);
              default -> true;
            })
        .map(c -> MyCallUp.from(c, Objects.equals(c.getPerson().getId(), me), now))
        .toList();
  }

  /**
   * Responde a una convocatoria o cambia la respuesta, hasta la fecha límite (H45).
   *
   * @throws ResourceNotFoundException si no existe o no es mía ni de un menor a mi cargo
   * @throws InvalidFieldException si la respuesta no es asisto o no asisto
   * @throws ConflictException si ya pasó la fecha límite o el partido se canceló
   */
  @Transactional
  public MyCallUp answer(long userId, Long callUpId, CallUpAnswerRequest request) {
    var me = personOf(userId);
    var callUp =
        callUps
            .findById(callUpId)
            .filter(c -> me != null && people(me).contains(c.getPerson().getId()))
            .orElseThrow(() -> new ResourceNotFoundException(CALL_UP, callUpId));
    if (request.response() == CallUpResponseValue.PENDING) {
      throw new InvalidFieldException("response", "Responde asisto o no asisto");
    }
    var now = Instant.now();
    if (!callUp.isOpenAt(now)) {
      var deadline = callUp.getRespondBy().atZone(ClubTime.ZONE);
      throw new ConflictException(
          "El plazo para responder terminó el "
              + DAY.format(deadline).replace(".", "")
              + " a las "
              + TIME.format(deadline));
    }
    if (callUp.getMatch().getStatus() == MatchStatus.CANCELLED) {
      throw new ConflictException("El partido se ha cancelado: ya no hace falta responder");
    }
    var comment = request.comment() == null ? null : request.comment().strip();
    callUp.answer(
        request.response(), comment == null || comment.isEmpty() ? null : comment, userId, now);
    return MyCallUp.from(callUp, Objects.equals(callUp.getPerson().getId(), me), now);
  }

  /** Mi persona y los menores sin borrar de los que soy tutor. */
  private List<Long> people(Long me) {
    var people = new ArrayList<Long>();
    people.add(me);
    people.addAll(
        entityManager
            .createQuery(
                "SELECT g.minor.id FROM Guardianship g"
                    + " WHERE g.guardian.id = :me AND g.minor.deletedAt IS NULL",
                Long.class)
            .setParameter("me", me)
            .getResultList());
    return people;
  }

  /** La persona de la cuenta, o {@code null} si no tiene (el administrador inicial). */
  private Long personOf(long userId) {
    return users.findById(userId).map(User::getPerson).map(person -> person.getId()).orElse(null);
  }
}
