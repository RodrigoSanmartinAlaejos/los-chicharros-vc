-- Sets de cada partido y equipo que no se presentó (H38, H41; diccionario de datos de la fase 3).
-- Un ALTER por cambio (ADR-005): TiDB no admite algunos cambios juntos en un mismo ALTER.

-- Equipo que no se presentó, si el estado es FORFEITED. Sin ON DELETE: la columna sale en un
-- CHECK (error 3823 de TiDB, ADR-005); NO ACTION también impide borrar el equipo.
ALTER TABLE matches ADD COLUMN forfeited_team_id BIGINT UNSIGNED NULL AFTER away_sets;
ALTER TABLE matches ADD KEY idx_matches_forfeited_team_id (forfeited_team_id);
ALTER TABLE matches ADD CONSTRAINT fk_matches_forfeited_team
  FOREIGN KEY (forfeited_team_id) REFERENCES teams (id);
-- Un partido FORFEITED lleva el equipo que no se presentó (el local o el visitante) y 3-0 para el
-- otro. Que los demás estados lo lleven nulo lo garantiza el servicio: TiDB da por violada la
-- condición «forfeited_team_id IS NULL» en las filas que ya existían al añadir la columna, aunque
-- la columna esté a NULL (falló así en staging el 2026-12-13, #319; MySQL la acepta). ADR-005.
ALTER TABLE matches ADD CONSTRAINT ck_matches_forfeit CHECK (
  status <> 'FORFEITED'
  OR (forfeited_team_id = home_team_id AND home_sets = 0 AND away_sets = 3)
  OR (forfeited_team_id = away_team_id AND home_sets = 3 AND away_sets = 0));

-- Puntos de cada set. Sin columnas de auditoría: se guardan y se sustituyen junto con su partido,
-- y el historial de cambios (audit_log) guarda los anteriores. Que los sets vayan seguidos, que el
-- ganador llegue a 3 y que no haya sets después lo comprueba el servicio.
CREATE TABLE match_sets (
  match_id BIGINT UNSIGNED NOT NULL,
  number TINYINT UNSIGNED NOT NULL,
  home_points SMALLINT UNSIGNED NOT NULL,
  away_points SMALLINT UNSIGNED NOT NULL,
  UNIQUE KEY uk_match_sets_match_number (match_id, number),
  CONSTRAINT ck_match_sets_number CHECK (number BETWEEN 1 AND 5),
  -- El que gana llega a 25 (15 en el quinto) con al menos 2 de ventaja, o pasa de esa cifra con
  -- exactamente 2 (RNF-48)
  CONSTRAINT ck_match_sets_points CHECK (
    (number < 5 AND (
      (home_points = 25 AND away_points <= 23)
      OR (away_points = 25 AND home_points <= 23)
      OR (home_points > 25 AND home_points = away_points + 2)
      OR (away_points > 25 AND away_points = home_points + 2)))
    OR (number = 5 AND (
      (home_points = 15 AND away_points <= 13)
      OR (away_points = 15 AND home_points <= 13)
      OR (home_points > 15 AND home_points = away_points + 2)
      OR (away_points > 15 AND away_points = home_points + 2)))),
  CONSTRAINT fk_match_sets_match FOREIGN KEY (match_id) REFERENCES matches (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
