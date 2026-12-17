package com.loschicharros.api.audit;

import com.loschicharros.api.audit.dto.AuditLogEntry;
import com.loschicharros.api.common.audit.CurrentUser;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.matches.Match;
import com.loschicharros.api.people.Person;
import com.loschicharros.api.people.dto.PublicPerson;
import com.loschicharros.api.users.User;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Historial de cambios (RNF-45, RNF-47): anota cada cambio dentro de la transacción que lo hace
 * (H38), de modo que si algo falla después la fila no se guarda, y lo enseña al administrador
 * (H43).
 */
@Service
public class AuditLogService {

  private final AuditLogRepository entries;
  private final CurrentUser currentUser;
  private final JsonMapper json;
  private final EntityManager entityManager;

  AuditLogService(
      AuditLogRepository entries,
      CurrentUser currentUser,
      JsonMapper json,
      EntityManager entityManager) {
    this.entries = entries;
    this.currentUser = currentUser;
    this.json = json;
    this.entityManager = entityManager;
  }

  /**
   * Página del historial con los filtros que lleguen, de lo más reciente a lo más antiguo (el orden
   * no se puede cambiar). Cada entrada dice qué registro es y quién hizo el cambio; los partidos y
   * las cuentas de la página se cargan de una vez.
   *
   * @param entityType tipo de registro, o {@code null}
   * @param entityId id del registro, o {@code null}
   * @param action acción, o {@code null}
   * @param pageable página y tamaño (se ignora el orden que llegue)
   */
  @Transactional(readOnly = true)
  public PageResponse<AuditLogEntry> search(
      AuditEntityType entityType, Long entityId, AuditAction action, Pageable pageable) {
    var page =
        entries.search(
            entityType,
            entityId,
            action,
            PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
    var matches =
        matches(
            page.getContent().stream()
                .filter(entry -> entry.getEntityType() == AuditEntityType.MATCH)
                .map(AuditLog::getEntityId)
                .collect(Collectors.toSet()));
    var users = users(page.getContent().stream().map(AuditLog::getChangedBy).toList());
    return PageResponse.from(
        page,
        entry ->
            new AuditLogEntry(
                entry.getId(),
                entry.getEntityType(),
                entry.getEntityId(),
                summary(matches.get(entry.getEntityId())),
                entry.getAction(),
                entry.getOldValue() == null ? null : json.readTree(entry.getOldValue()),
                json.readTree(entry.getNewValue()),
                changedBy(users.get(entry.getChangedBy())),
                entry.getChangedAt()));
  }

  /** «Alevín M. · Club Voleibol Alisios - Los Chicharros V.C. · jornada 3». */
  private static String summary(Match match) {
    if (match == null) {
      return "Partido borrado";
    }
    var category = match.getHomeTeam().getCategory();
    var gender =
        switch (category.getGender()) {
          case MALE -> " M.";
          case FEMALE -> " F.";
          case MIXED -> "";
        };
    return category.getName()
        + gender
        + " · "
        + match.getHomeTeam().getName()
        + " - "
        + match.getAwayTeam().getName()
        + " · jornada "
        + match.getMatchday().getNumber();
  }

  /** Nombre público de la persona de la cuenta, su email si no tiene o «Persona eliminada». */
  private static String changedBy(User user) {
    if (user == null) {
      return Person.DELETED_NAME;
    }
    var person = user.getPerson();
    if (person == null) {
      return user.getEmail();
    }
    if (person.isDeleted()) {
      return Person.DELETED_NAME;
    }
    return PublicPerson.from(person).displayName();
  }

  private Map<Long, Match> matches(Collection<Long> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return entityManager
        .createQuery(
            "SELECT m FROM Match m JOIN FETCH m.matchday JOIN FETCH m.homeTeam h"
                + " JOIN FETCH h.category JOIN FETCH m.awayTeam WHERE m.id IN :ids",
            Match.class)
        .setParameter("ids", ids)
        .getResultStream()
        .collect(Collectors.toMap(Match::getId, Function.identity()));
  }

  private Map<Long, User> users(List<Long> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return entityManager
        .createQuery("SELECT u FROM User u LEFT JOIN FETCH u.person WHERE u.id IN :ids", User.class)
        .setParameter("ids", ids.stream().distinct().toList())
        .getResultStream()
        .collect(Collectors.toMap(User::getId, Function.identity()));
  }

  /**
   * Anota un cambio hecho por la cuenta de la petición.
   *
   * @param entityType tipo de registro
   * @param entityId id del registro
   * @param action qué se hizo
   * @param oldValue valor anterior (se guarda en JSON), o {@code null} si no había
   * @param newValue valor nuevo (se guarda en JSON)
   * @throws IllegalStateException si la petición no tiene sesión: todo cambio tiene autor
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(
      AuditEntityType entityType,
      Long entityId,
      AuditAction action,
      Object oldValue,
      Object newValue) {
    var changedBy =
        currentUser
            .id()
            .orElseThrow(() -> new IllegalStateException("Un cambio del historial sin autor"));
    entries.save(
        new AuditLog(
            entityType,
            entityId,
            action,
            oldValue == null ? null : json.writeValueAsString(oldValue),
            json.writeValueAsString(newValue),
            changedBy,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }
}
