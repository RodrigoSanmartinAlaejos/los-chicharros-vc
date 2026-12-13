-- Clasificación calculada (H39, diccionario de datos de la fase 3): deja de editarse a mano y pasa
-- a ser una caché que StandingService regenera entera para una competición con sus partidos.
-- Puntos de juego (para el cociente de puntos, desde que haya puntos por set), puesto tras los
-- desempates, empate sin resolver y racha de los últimos 5 partidos (H52).
ALTER TABLE standings
  ADD COLUMN game_points_won INT UNSIGNED NOT NULL DEFAULT 0 AFTER sets_lost,
  ADD COLUMN game_points_lost INT UNSIGNED NOT NULL DEFAULT 0 AFTER game_points_won,
  ADD COLUMN position SMALLINT UNSIGNED NOT NULL DEFAULT 0 AFTER penalty_points,
  ADD COLUMN tie_unresolved BOOLEAN NOT NULL DEFAULT FALSE AFTER position,
  ADD COLUMN form VARCHAR(5) NULL AFTER tie_unresolved;
