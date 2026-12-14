-- Asistencia a los entrenamientos (H49, H50, H51; diccionario de datos de la fase 3). Una fila por
-- entrenamiento y jugador de la plantilla al pasar lista; pasarla otra vez sustituye las filas de la
-- sesión. Borrar el entrenamiento borra su lista. El CHECK solo usa columnas de esta misma tabla
-- nueva y ninguna clave ajena (ADR-005).
CREATE TABLE attendances (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  session_id BIGINT UNSIGNED NOT NULL,
  person_id BIGINT UNSIGNED NOT NULL,
  present BOOLEAN NOT NULL,
  absence_reason VARCHAR(100) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT uk_attendances_session_person UNIQUE (session_id, person_id),
  CONSTRAINT ck_attendances_reason CHECK (present = FALSE OR absence_reason IS NULL),
  KEY idx_attendances_person_id (person_id),
  KEY idx_attendances_created_by (created_by),
  KEY idx_attendances_updated_by (updated_by),
  CONSTRAINT fk_attendances_session FOREIGN KEY (session_id) REFERENCES training_sessions (id)
    ON DELETE CASCADE,
  CONSTRAINT fk_attendances_person FOREIGN KEY (person_id) REFERENCES people (id),
  CONSTRAINT fk_attendances_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_attendances_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
