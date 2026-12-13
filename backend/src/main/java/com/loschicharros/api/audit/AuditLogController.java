package com.loschicharros.api.audit;

import com.loschicharros.api.audit.dto.AuditLogEntry;
import com.loschicharros.api.common.web.PageResponse;
import com.loschicharros.api.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Historial de cambios (contrato OpenAPI, etiqueta «Historial»; H43). Solo del administrador y solo
 * para leer: no hay ninguna ruta para editarlo ni borrarlo (RNF-47).
 */
@Tag(name = "Historial")
@RestController
@RequestMapping("/api/v1/admin/audit-log")
class AuditLogController {

  private final AuditLogService auditLog;

  AuditLogController(AuditLogService auditLog) {
    this.auditLog = auditLog;
  }

  @PreAuthorize(Roles.ONLY_ADMIN)
  @Operation(
      summary = "Historial de cambios",
      description =
          "Del más reciente al más antiguo; solo se añade, no hay ruta para editarlo ni borrarlo"
              + " (H43, RNF-47).")
  @GetMapping
  PageResponse<AuditLogEntry> search(
      @RequestParam(required = false) AuditEntityType entityType,
      @Parameter(description = "Solo los cambios de ese registro") @RequestParam(required = false)
          Long entityId,
      @Parameter(description = "Solo los cambios de esa acción") @RequestParam(required = false)
          AuditAction action,
      @ParameterObject Pageable pageable) {
    return auditLog.search(entityType, entityId, action, pageable);
  }
}
