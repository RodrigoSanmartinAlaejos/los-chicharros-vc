-- Historial de cambios de los resultados (H38, H40, H41, H43; diccionario de datos de la fase 3).
-- Solo se inserta: no hay ruta para editarlo ni borrarlo (RNF-47). Sin columnas de auditoría: la
-- fila ya dice quién y cuándo. entity_id sin clave ajena: el historial se conserva aunque el
-- registro se borre.
CREATE TABLE audit_log (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  entity_type VARCHAR(30) NOT NULL,
  entity_id BIGINT UNSIGNED NOT NULL,
  action VARCHAR(30) NOT NULL,
  old_value JSON NULL,
  new_value JSON NOT NULL,
  changed_by BIGINT UNSIGNED NOT NULL,
  changed_at DATETIME(6) NOT NULL,
  CONSTRAINT ck_audit_log_entity_type CHECK (entity_type IN ('MATCH')),
  CONSTRAINT ck_audit_log_action CHECK (
    action IN ('RESULT_ENTERED', 'RESULT_CORRECTED', 'FORFEIT_RECORDED')),
  KEY idx_audit_log_entity (entity_type, entity_id, changed_at),
  KEY idx_audit_log_changed_at (changed_at),
  KEY idx_audit_log_changed_by (changed_by),
  CONSTRAINT fk_audit_log_changed_by FOREIGN KEY (changed_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
