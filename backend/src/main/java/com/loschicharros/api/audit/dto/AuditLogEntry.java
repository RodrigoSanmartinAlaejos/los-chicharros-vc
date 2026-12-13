package com.loschicharros.api.audit.dto;

import com.loschicharros.api.audit.AuditAction;
import com.loschicharros.api.audit.AuditEntityType;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

/**
 * Una entrada del historial (contrato OpenAPI, {@code AuditLogEntry}, H43). {@code summary} dice
 * qué registro es, legible; {@code oldValue} y {@code newValue} son lo que se guardó (en un
 * partido, {@code MatchResultSnapshot}); {@code changedBy}, el nombre público de la persona de la
 * cuenta, su email si no tiene persona o «Persona eliminada».
 */
public record AuditLogEntry(
    Long id,
    AuditEntityType entityType,
    Long entityId,
    String summary,
    AuditAction action,
    JsonNode oldValue,
    JsonNode newValue,
    String changedBy,
    Instant changedAt) {}
