-- Clasificación calculada (H39, diccionario de datos de la fase 3): deja de editarse a mano y pasa
-- a ser una caché que StandingService regenera entera para una competición con sus partidos.
-- Puntos de juego (para el cociente de puntos, desde que haya puntos por set), puesto tras los
-- desempates, empate sin resolver y racha de los últimos 5 partidos (H52).
-- Un ALTER por columna: TiDB no admite en un mismo ALTER un AFTER que nombre una columna que se
-- añade en ese ALTER (ADR-005; falló así en staging el 2026-12-13, #314).
ALTER TABLE standings ADD COLUMN game_points_won INT UNSIGNED NOT NULL DEFAULT 0 AFTER sets_lost;
ALTER TABLE standings ADD COLUMN game_points_lost INT UNSIGNED NOT NULL DEFAULT 0 AFTER game_points_won;
ALTER TABLE standings ADD COLUMN position SMALLINT UNSIGNED NOT NULL DEFAULT 0 AFTER penalty_points;
ALTER TABLE standings ADD COLUMN tie_unresolved BOOLEAN NOT NULL DEFAULT FALSE AFTER position;
ALTER TABLE standings ADD COLUMN form VARCHAR(5) NULL AFTER tie_unresolved;
