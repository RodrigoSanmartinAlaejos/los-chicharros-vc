package com.loschicharros.api.audit;

import com.loschicharros.api.common.audit.CurrentUser;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Anota cambios en el historial (H38, RNF-45, RNF-47). Se llama dentro de la transacción que hace
 * el cambio: si algo falla después, la fila no se guarda.
 */
@Service
public class AuditLogService {

  private final AuditLogRepository entries;
  private final CurrentUser currentUser;
  private final JsonMapper json;

  AuditLogService(AuditLogRepository entries, CurrentUser currentUser, JsonMapper json) {
    this.entries = entries;
    this.currentUser = currentUser;
    this.json = json;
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
