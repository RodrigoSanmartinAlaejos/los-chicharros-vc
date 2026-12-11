-- Tutelas (diccionario de datos de la fase 2, H31): qué adulto es madre, padre o tutor legal de cada
-- menor. Que el tutor sea adulto y el menor no lo sea lo comprueba el servicio con las fechas de
-- nacimiento. Las claves a people van sin ON DELETE (salen en un CHECK, error 3823 de TiDB,
-- ADR-005); las personas se borran con borrado lógico, así que sus tutelas se quedan para el
-- historial y las consultas las excluyen.
CREATE TABLE guardianships (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  guardian_id BIGINT UNSIGNED NOT NULL,
  minor_id BIGINT UNSIGNED NOT NULL,
  relationship VARCHAR(30) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  created_by BIGINT UNSIGNED NULL,
  updated_by BIGINT UNSIGNED NULL,
  CONSTRAINT uk_guardianships_guardian_minor UNIQUE (guardian_id, minor_id),
  CONSTRAINT ck_guardianships_relationship
    CHECK (relationship IN ('MOTHER', 'FATHER', 'LEGAL_GUARDIAN')),
  CONSTRAINT ck_guardianships_distinct_people CHECK (guardian_id <> minor_id),
  KEY idx_guardianships_minor_id (minor_id),
  KEY idx_guardianships_created_by (created_by),
  KEY idx_guardianships_updated_by (updated_by),
  CONSTRAINT fk_guardianships_guardian FOREIGN KEY (guardian_id) REFERENCES people (id),
  CONSTRAINT fk_guardianships_minor FOREIGN KEY (minor_id) REFERENCES people (id),
  CONSTRAINT fk_guardianships_created_by FOREIGN KEY (created_by) REFERENCES users (id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_guardianships_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
