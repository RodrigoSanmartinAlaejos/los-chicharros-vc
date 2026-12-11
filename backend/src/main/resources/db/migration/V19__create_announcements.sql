-- Avisos (diccionario de datos de la fase 2, H34): al club, a un equipo o a una persona, en texto
-- plano. author_name guarda la firma con la que se publicó (el nombre corto del entrenador o el
-- área del panel), para que no cambie si cambian los roles de la cuenta. team_id y recipient_id
-- salen en el CHECK, así que van sin ON DELETE (error 3823 de TiDB, ADR-005): los avisos de un
-- equipo los borra el servicio antes que el equipo, y las personas se borran con borrado lógico.
CREATE TABLE announcements (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  author_id BIGINT UNSIGNED NOT NULL,
  author_name VARCHAR(60) NOT NULL,
  audience VARCHAR(30) NOT NULL,
  team_id BIGINT UNSIGNED NULL,
  recipient_id BIGINT UNSIGNED NULL,
  title VARCHAR(150) NOT NULL,
  body TEXT NOT NULL,
  published_at DATETIME(6) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT ck_announcements_audience CHECK (
    (audience = 'CLUB' AND team_id IS NULL AND recipient_id IS NULL)
    OR (audience = 'TEAM' AND team_id IS NOT NULL AND recipient_id IS NULL)
    OR (audience = 'PERSON' AND team_id IS NULL AND recipient_id IS NOT NULL)),
  KEY idx_announcements_team_id (team_id),
  KEY idx_announcements_recipient_id (recipient_id),
  KEY idx_announcements_published_at (published_at),
  KEY idx_announcements_author_id (author_id),
  KEY idx_announcements_created_by (created_by),
  KEY idx_announcements_updated_by (updated_by),
  CONSTRAINT fk_announcements_author FOREIGN KEY (author_id) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_announcements_team FOREIGN KEY (team_id) REFERENCES teams (id),
  CONSTRAINT fk_announcements_recipient FOREIGN KEY (recipient_id) REFERENCES people (id),
  CONSTRAINT fk_announcements_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_announcements_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
