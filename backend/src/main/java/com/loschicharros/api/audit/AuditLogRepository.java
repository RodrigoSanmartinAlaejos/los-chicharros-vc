package com.loschicharros.api.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Historial de cambios: solo guardar y leer (H38, H43). Extiende {@link Repository} y no {@code
 * JpaRepository} para que no exista ningún método de borrar (RNF-47).
 */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

  AuditLog save(AuditLog entry);

  /**
   * Entradas con los filtros que lleguen (cualquiera puede ser {@code null}), de la más reciente a
   * la más antigua.
   */
  @Query(
      "SELECT a FROM AuditLog a WHERE (:entityType IS NULL OR a.entityType = :entityType)"
          + " AND (:entityId IS NULL OR a.entityId = :entityId)"
          + " AND (:action IS NULL OR a.action = :action)"
          + " ORDER BY a.changedAt DESC, a.id DESC")
  Page<AuditLog> search(
      @Param("entityType") AuditEntityType entityType,
      @Param("entityId") Long entityId,
      @Param("action") AuditAction action,
      Pageable pageable);
}
