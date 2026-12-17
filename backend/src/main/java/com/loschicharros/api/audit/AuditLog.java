package com.loschicharros.api.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Una fila del historial de cambios (tabla {@code audit_log}). Solo se inserta: no tiene setters y
 * Hibernate no la actualiza nunca (RNF-47). Los valores van en JSON.
 */
@Entity
@Immutable
@Table(name = "audit_log")
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "entity_type", nullable = false, length = 30)
  private AuditEntityType entityType;

  @Column(name = "entity_id", nullable = false)
  private Long entityId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private AuditAction action;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "old_value")
  private String oldValue;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "new_value", nullable = false)
  private String newValue;

  @Column(name = "changed_by", nullable = false)
  private Long changedBy;

  @Column(name = "changed_at", nullable = false)
  private Instant changedAt;

  protected AuditLog() {}

  AuditLog(
      AuditEntityType entityType,
      Long entityId,
      AuditAction action,
      String oldValue,
      String newValue,
      Long changedBy,
      Instant changedAt) {
    this.entityType = entityType;
    this.entityId = entityId;
    this.action = action;
    this.oldValue = oldValue;
    this.newValue = newValue;
    this.changedBy = changedBy;
    this.changedAt = changedAt;
  }

  public Long getId() {
    return id;
  }

  public AuditEntityType getEntityType() {
    return entityType;
  }

  public Long getEntityId() {
    return entityId;
  }

  public AuditAction getAction() {
    return action;
  }

  public String getOldValue() {
    return oldValue;
  }

  public String getNewValue() {
    return newValue;
  }

  public Long getChangedBy() {
    return changedBy;
  }

  public Instant getChangedAt() {
    return changedAt;
  }
}
