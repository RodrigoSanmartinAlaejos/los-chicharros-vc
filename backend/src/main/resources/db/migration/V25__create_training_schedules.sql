-- Horario semanal de entrenamientos y sus sesiones (H47, H48; diccionario de datos de la fase 3).
-- Cada franja (día, hora de Canarias, duración e instalación) genera sus sesiones desde hoy hasta el
-- final de la temporada. Una sesión sin franja es suelta (H48) o quedó así al quitar la franja.
-- Dos tablas nuevas sin ALTER; los CHECK solo usan columnas de su propia tabla (ADR-005).
CREATE TABLE training_schedules (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  team_id BIGINT UNSIGNED NOT NULL,
  venue_id BIGINT UNSIGNED NOT NULL,
  day_of_week TINYINT UNSIGNED NOT NULL,
  start_time TIME NOT NULL,
  duration_minutes SMALLINT UNSIGNED NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT ck_training_schedules_day CHECK (day_of_week BETWEEN 1 AND 7),
  CONSTRAINT ck_training_schedules_duration CHECK (duration_minutes BETWEEN 15 AND 300),
  KEY idx_training_schedules_team_id (team_id),
  KEY idx_training_schedules_venue_id (venue_id),
  KEY idx_training_schedules_created_by (created_by),
  KEY idx_training_schedules_updated_by (updated_by),
  CONSTRAINT fk_training_schedules_team FOREIGN KEY (team_id) REFERENCES teams (id)
    ON DELETE CASCADE,
  CONSTRAINT fk_training_schedules_venue FOREIGN KEY (venue_id) REFERENCES venues (id),
  CONSTRAINT fk_training_schedules_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_training_schedules_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE training_sessions (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  team_id BIGINT UNSIGNED NOT NULL,
  schedule_id BIGINT UNSIGNED NULL,
  venue_id BIGINT UNSIGNED NOT NULL,
  starts_at DATETIME(6) NOT NULL,
  duration_minutes SMALLINT UNSIGNED NOT NULL,
  cancelled BOOLEAN NOT NULL DEFAULT FALSE,
  attendance_taken_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT uk_training_sessions_schedule_starts UNIQUE (schedule_id, starts_at),
  CONSTRAINT ck_training_sessions_duration CHECK (duration_minutes BETWEEN 15 AND 300),
  KEY idx_training_sessions_team_starts (team_id, starts_at),
  KEY idx_training_sessions_schedule_id (schedule_id),
  KEY idx_training_sessions_venue_id (venue_id),
  KEY idx_training_sessions_created_by (created_by),
  KEY idx_training_sessions_updated_by (updated_by),
  CONSTRAINT fk_training_sessions_team FOREIGN KEY (team_id) REFERENCES teams (id)
    ON DELETE CASCADE,
  CONSTRAINT fk_training_sessions_schedule FOREIGN KEY (schedule_id)
    REFERENCES training_schedules (id) ON DELETE SET NULL,
  CONSTRAINT fk_training_sessions_venue FOREIGN KEY (venue_id) REFERENCES venues (id),
  CONSTRAINT fk_training_sessions_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_training_sessions_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
