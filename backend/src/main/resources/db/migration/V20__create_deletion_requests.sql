-- Peticiones de borrado de datos (diccionario de datos de la fase 2, H37, RNF-20): la cuenta pide
-- que se borren sus datos y el administrador la atiende antes de due_at (30 días). Sin columnas de
-- auditoría: tiene sus propias fechas y quién la atendió. Solo puede haber una pendiente por
-- cuenta; lo comprueba el servicio.
CREATE TABLE deletion_requests (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  requested_at DATETIME(6) NOT NULL,
  due_at DATETIME(6) NOT NULL,
  completed_at DATETIME(6) NULL,
  completed_by BIGINT UNSIGNED NULL,
  KEY idx_deletion_requests_user_id (user_id),
  KEY idx_deletion_requests_completed_at (completed_at),
  KEY idx_deletion_requests_completed_by (completed_by),
  CONSTRAINT fk_deletion_requests_user FOREIGN KEY (user_id) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_deletion_requests_completed_by FOREIGN KEY (completed_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
