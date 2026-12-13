-- Semilla de dev y staging: los puntos de cada set de los partidos del club ya jugados de
-- matches.csv (docs/04-datos/datos-ejemplo/), coherentes con su marcador (H38). Los partidos entre
-- rivales se quedan sin sets. No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.
-- Es repetible e idempotente: un partido que ya tiene sets o cuyo marcador cambió no se toca.
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 2 AS number, 22 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 12 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 21 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 21 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 13 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 2 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 28 AS home_points, 26 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 22 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 18 AS away_points UNION ALL SELECT 3 AS number, 26 AS home_points, 28 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 12 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 6 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 3 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 16 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 12 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 10 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND c.name = 'Liga Insular Alevín masculina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 27 AS home_points, 29 AS away_points UNION ALL SELECT 2 AS number, 27 AS home_points, 29 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 13 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 2 AS number, 21 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 16 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 5 AS number, 12 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 20 AS away_points UNION ALL SELECT 2 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 16 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 2 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 5 AS number, 7 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 17 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 23 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 19 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND c.name = 'Liga Insular Alevín femenina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Alevín' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 16 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 12 AS away_points UNION ALL SELECT 5 AS number, 17 AS home_points, 19 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 3 AS number, 19 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 21 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 22 AS away_points UNION ALL SELECT 2 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 27 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 6 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 22 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 19 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 23 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 22 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 13 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 19 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 13 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND c.name = 'Liga Insular Infantil masculina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 12 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 21 AS away_points UNION ALL SELECT 3 AS number, 21 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 12 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 22 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 23 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 9 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 13 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 3 AS number, 10 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 28 AS home_points, 26 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 16 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 27 AS home_points, 29 AS away_points UNION ALL SELECT 3 AS number, 10 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 12 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Infantil femenina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Infantil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 2 AS number, 10 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 13 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 10 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Club Voleibol Cardonal Alto')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 26 AS home_points, 28 AS away_points UNION ALL SELECT 3 AS number, 17 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Atlántico Norte Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 2 AS number, 27 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 21 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 24 AS home_points, 26 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 23 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 10 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 2 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 18 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 10 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND c.name = 'Liga Insular Cadete masculina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 12 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 20 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Club Voleibol Cardonal Alto')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 18 AS away_points UNION ALL SELECT 3 AS number, 18 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 6 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Atlántico Norte Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 29 AS home_points, 27 AS away_points UNION ALL SELECT 2 AS number, 26 AS home_points, 28 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 13 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 18 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 19 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 24 AS home_points, 26 AS away_points UNION ALL SELECT 3 AS number, 10 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 19 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 3 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 17 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 24 AS home_points, 26 AS away_points UNION ALL SELECT 2 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 4 AS number, 21 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND c.name = 'Liga Insular Cadete femenina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Cadete' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 27 AS home_points, 29 AS away_points UNION ALL SELECT 2 AS number, 21 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 19 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 12 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 24 AS home_points, 26 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 18 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 22 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 23 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 10 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 22 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 23 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 13 AS away_points UNION ALL SELECT 2 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 18 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 27 AS home_points, 29 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 17 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND c.name = 'Liga Insular Juvenil masculina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 18 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 12 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 17 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 29 AS home_points, 27 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 7 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 11 AS away_points UNION ALL SELECT 3 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 13 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 18 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 11 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 26 AS home_points, 28 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Club Voleibol Alisios')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 13 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 15 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND c.name = 'Liga Insular Juvenil femenina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Juvenil' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 20 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 18 AS away_points UNION ALL SELECT 3 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 13 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Club Voleibol Cardonal Alto')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 27 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 16 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 5 AS number, 9 AS home_points, 15 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Atlántico Norte Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 2 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 26 AS home_points, 24 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 21 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 10 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 20 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 3 AS number, 24 AS home_points, 26 AS away_points UNION ALL SELECT 4 AS number, 21 AS home_points, 25 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 7 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 2 AS number, 16 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 12 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 15 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 22 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 21 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND c.name = 'Liga Insular Sénior masculina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'MALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 10 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 11 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 1 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Club Voleibol Cardonal Alto')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 20 AS away_points UNION ALL SELECT 2 AS number, 18 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 15 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 5 AS number, 15 AS home_points, 6 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 2 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Atlántico Norte Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 2
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 26 AS home_points, 28 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 19 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 17 AS away_points UNION ALL SELECT 4 AS number, 25 AS home_points, 21 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 3 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Club Voleibol Tabaiba')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 1
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 19 AS home_points, 25 AS away_points UNION ALL SELECT 2 AS number, 21 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 23 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 4 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Roque Vóley') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 0 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 14 AS away_points UNION ALL SELECT 2 AS number, 25 AS home_points, 18 AS away_points UNION ALL SELECT 3 AS number, 25 AS home_points, 22 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 5 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Club Voleibol Malpaís')
  AND x.status = 'FINISHED' AND x.home_sets = 3 AND x.away_sets = 0
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
INSERT INTO match_sets (match_id, number, home_points, away_points)
  SELECT x.id, s.number, s.home_points, s.away_points
  FROM (SELECT 1 AS number, 25 AS home_points, 15 AS away_points UNION ALL SELECT 2 AS number, 14 AS home_points, 25 AS away_points UNION ALL SELECT 3 AS number, 17 AS home_points, 25 AS away_points UNION ALL SELECT 4 AS number, 22 AS home_points, 25 AS away_points) s
  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id JOIN competitions c ON c.id = md.competition_id
  WHERE c.season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND c.category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND c.name = 'Liga Insular Sénior femenina' AND md.number = 6 AND x.home_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Vóley Barlovento') AND x.away_team_id = (SELECT id FROM teams WHERE season_id = (SELECT id FROM seasons WHERE name = '2026-27') AND category_id = (SELECT id FROM categories WHERE name = 'Sénior' AND gender = 'FEMALE') AND name = 'Los Chicharros V.C.')
  AND x.status = 'FINISHED' AND x.home_sets = 1 AND x.away_sets = 3
  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);
