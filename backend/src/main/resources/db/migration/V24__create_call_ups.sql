-- Convocatorias (H44, H45, H46; diccionario de datos de la fase 3). Una fila por partido y persona
-- convocada, con el equipo del club con el que se convoca (puede venir de otro equipo del club) y la
-- fecha límite, que comparten todos los convocados de un partido y se guarda en cada fila para
-- poder añadir a alguien después. Quitar a un convocado borra su fila; borrar el partido borra su
-- convocatoria. El CHECK solo usa response, de esta misma tabla nueva (ADR-005).
CREATE TABLE call_ups (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  match_id BIGINT UNSIGNED NOT NULL,
  team_id BIGINT UNSIGNED NOT NULL,
  person_id BIGINT UNSIGNED NOT NULL,
  response VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  comment VARCHAR(200) NULL,
  respond_by DATETIME(6) NOT NULL,
  responded_at DATETIME(6) NULL,
  responded_by BIGINT UNSIGNED NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT uk_call_ups_match_person UNIQUE (match_id, person_id),
  CONSTRAINT ck_call_ups_response CHECK (response IN ('PENDING', 'ATTENDING', 'NOT_ATTENDING')),
  KEY idx_call_ups_person_id (person_id),
  KEY idx_call_ups_team_id (team_id),
  KEY idx_call_ups_responded_by (responded_by),
  KEY idx_call_ups_created_by (created_by),
  KEY idx_call_ups_updated_by (updated_by),
  CONSTRAINT fk_call_ups_match FOREIGN KEY (match_id) REFERENCES matches (id) ON DELETE CASCADE,
  CONSTRAINT fk_call_ups_team FOREIGN KEY (team_id) REFERENCES teams (id),
  CONSTRAINT fk_call_ups_person FOREIGN KEY (person_id) REFERENCES people (id),
  CONSTRAINT fk_call_ups_responded_by FOREIGN KEY (responded_by) REFERENCES users (id)
    ON DELETE SET NULL,
  CONSTRAINT fk_call_ups_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_call_ups_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
