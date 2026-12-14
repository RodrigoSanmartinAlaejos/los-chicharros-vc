// Escribe las semillas SQL de dev y staging (backend/src/main/resources/db/seed/) a partir de los
// CSV de docs/04-datos/datos-ejemplo/. Solo las de tablas que ya tienen migración: cada historia
// añade aquí la suya (docs/04-datos/datos-ejemplo.md, «De CSV a semilla»).
//
// Las semillas son migraciones repetibles de Flyway: se vuelven a aplicar cuando cambia el fichero,
// así que cada INSERT comprueba antes que la fila no existe y nunca duplica datos.
//
// Uso: node scripts/datos-ejemplo/semillas.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..', '..');
const csvDir = path.join(root, 'docs', '04-datos', 'datos-ejemplo');
const seedDir = path.join(root, 'backend', 'src', 'main', 'resources', 'db', 'seed');

/** Lee un CSV con cabecera; admite campos entre comillas con comas y comillas dobladas dentro. */
function readCsv(name) {
  const text = readFileSync(path.join(csvDir, name), 'utf8').replace(/\r\n/g, '\n').trimEnd();
  const rows = [];
  let row = [];
  let field = '';
  let quoted = false;
  for (let i = 0; i < text.length; i++) {
    const char = text[i];
    if (quoted) {
      if (char === '"' && text[i + 1] === '"') {
        field += '"';
        i++;
      } else if (char === '"') {
        quoted = false;
      } else {
        field += char;
      }
    } else if (char === '"') {
      quoted = true;
    } else if (char === ',') {
      row.push(field);
      field = '';
    } else if (char === '\n') {
      row.push(field);
      rows.push(row);
      row = [];
      field = '';
    } else {
      field += char;
    }
  }
  row.push(field);
  rows.push(row);
  const [header, ...data] = rows;
  return data.map((values) => Object.fromEntries(header.map((key, i) => [key, values[i] ?? ''])));
}

/** Literal SQL: texto entre comillas simples, o NULL si va vacío. */
const text = (value) =>
  value === '' ? 'NULL' : `'${value.replace(/\\/g, '\\\\').replace(/'/g, "''")}'`;
const bool = (value) => (value === 'true' ? 'TRUE' : 'FALSE');

function writeSeed(file, header, statements) {
  const content = `${header.map((line) => `-- ${line}`).join('\n')}\n${statements.join('\n')}\n`;
  writeFileSync(path.join(seedDir, file), content);
  console.log(`${file}: ${statements.length} filas`);
}

// ---------- people (H16) ----------
// Sin clave única natural: la persona se reconoce por nombre, apellidos y fecha de nacimiento
// (<=> también compara los NULL). Una persona borrada en el panel no se vuelve a crear.
const people = readCsv('people.csv').map(
  (p) =>
    'INSERT INTO people (first_name, last_name, birth_date, photo_url, image_consent, created_at,' +
    ' updated_at)\n' +
    `  SELECT ${text(p.first_name)}, ${text(p.last_name)}, ${text(p.birth_date)},` +
    ` ${text(p.photo_url)}, ${bool(p.image_consent)}, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n` +
    '  FROM DUAL\n' +
    `  WHERE NOT EXISTS (SELECT 1 FROM people WHERE first_name = ${text(p.first_name)}` +
    ` AND last_name = ${text(p.last_name)} AND birth_date <=> ${text(p.birth_date)});`,
);
writeSeed(
  'R__seed_02_people.sql',
  [
    'Semilla de dev y staging: los jugadores y entrenadores de docs/04-datos/datos-ejemplo/people.csv.',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs. Es repetible e idempotente.',
  ],
  people,
);

// ---------- teams y team_memberships (H17) ----------
// Los códigos de los CSV se convierten en subconsultas: la categoría por nombre y sexo, la
// temporada por nombre y la persona por nombre, apellidos y fecha de nacimiento.
const categories = Object.fromEntries(readCsv('categories.csv').map((c) => [c.code, c]));
const categoryId = (code) =>
  `(SELECT id FROM categories WHERE name = ${text(categories[code].name)}` +
  ` AND gender = ${text(categories[code].gender)})`;
const seasonId = (name) => `(SELECT id FROM seasons WHERE name = ${text(name)})`;

const teamRows = readCsv('teams.csv');
const teams = teamRows.map(
  (t) =>
    'INSERT IGNORE INTO teams (season_id, category_id, name, own_club, crest_url, created_at,' +
    ' updated_at)\n' +
    `  SELECT ${seasonId(t.season)}, ${categoryId(t.category)}, ${text(t.name)},` +
    ` ${bool(t.own_club)}, ${text(t.crest_url)}, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6);`,
);

const teamByCode = Object.fromEntries(teamRows.map((t) => [t.code, t]));
const personByCode = Object.fromEntries(readCsv('people.csv').map((p) => [p.code, p]));
const memberships = readCsv('team_memberships.csv').map((m) => {
  const t = teamByCode[m.team];
  const p = personByCode[m.person];
  const shirt = m.shirt_number === '' ? 'NULL' : m.shirt_number;
  return (
    'INSERT IGNORE INTO team_memberships (team_id, person_id, type, shirt_number, position,' +
    ' created_at, updated_at)\n' +
    `  SELECT t.id, p.id, ${text(m.type)}, ${shirt}, ${text(m.position)}, UTC_TIMESTAMP(6),` +
    ' UTC_TIMESTAMP(6)\n' +
    `  FROM teams t, people p WHERE t.season_id = ${seasonId(t.season)}` +
    ` AND t.category_id = ${categoryId(t.category)} AND t.name = ${text(t.name)}` +
    ` AND p.first_name = ${text(p.first_name)} AND p.last_name = ${text(p.last_name)}` +
    ` AND p.birth_date <=> ${text(p.birth_date)} AND p.deleted_at IS NULL;`
  );
});
writeSeed(
  'R__seed_03_teams.sql',
  [
    'Semilla de dev y staging: equipos y plantillas de teams.csv y team_memberships.csv',
    '(docs/04-datos/datos-ejemplo/). No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: INSERT IGNORE sobre las claves únicas de los equipos y las plantillas.',
  ],
  [
    ...teams,
    // Hasta el sprint 5 los equipos del club llevaban la camiseta (equipo.svg) como escudo: en las
    // bases que ya tienen la semilla, INSERT IGNORE no lo cambiaría
    "UPDATE teams SET crest_url = '/escudo.svg' WHERE crest_url = '/assets/imagenes/equipo.svg';",
    ...memberships,
  ],
);

// ---------- competitions y matchdays (H18) ----------
// La competición se reconoce por temporada, categoría y nombre (clave única); la jornada, por su
// competición y su número.
const competitionRows = readCsv('competitions.csv');
const competitionByCode = Object.fromEntries(competitionRows.map((c) => [c.code, c]));
const competitionWhere = (c) =>
  `c.season_id = ${seasonId(c.season)} AND c.category_id = ${categoryId(c.category)}` +
  ` AND c.name = ${text(c.name)}`;
const competitions = competitionRows.map(
  (c) =>
    'INSERT IGNORE INTO competitions (season_id, category_id, name, federation,' +
    ' forfeit_penalty_points, created_at, updated_at)\n' +
    `  SELECT ${seasonId(c.season)}, ${categoryId(c.category)}, ${text(c.name)},` +
    ` ${text(c.federation)}, ${c.forfeit_penalty_points}, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6);`,
);
const matchdays = readCsv('matchdays.csv').map((m) => {
  const c = competitionByCode[m.competition];
  return (
    'INSERT IGNORE INTO matchdays (competition_id, number, scheduled_date, created_at,' +
    ' updated_at)\n' +
    `  SELECT c.id, ${m.number}, ${text(m.scheduled_date)}, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)` +
    ` FROM competitions c WHERE ${competitionWhere(c)};`
  );
});
writeSeed(
  'R__seed_04_competitions.sql',
  [
    'Semilla de dev y staging: competiciones y jornadas de competitions.csv y matchdays.csv',
    '(docs/04-datos/datos-ejemplo/). No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: INSERT IGNORE sobre las claves únicas de las competiciones y las jornadas.',
  ],
  [...competitions, ...matchdays],
);

// ---------- matches (H19) ----------
// Sin clave única natural: el partido se reconoce por su jornada y sus dos equipos (un equipo
// juega una vez por jornada). El pabellón, por su nombre.
const teamId = (code) => {
  const t = teamByCode[code];
  return (
    `(SELECT id FROM teams WHERE season_id = ${seasonId(t.season)}` +
    ` AND category_id = ${categoryId(t.category)} AND name = ${text(t.name)})`
  );
};
const venueByCode = Object.fromEntries(readCsv('venues.csv').map((v) => [v.code, v]));
const venueId = (code) =>
  code === '' ? 'NULL' : `(SELECT id FROM venues WHERE name = ${text(venueByCode[code].name)})`;
const sets = (value) => (value === '' ? 'NULL' : value);
const matchRows = readCsv('matches.csv').map((m) => {
  const c = competitionByCode[m.competition];
  const startsAt = m.starts_at.replace('T', ' ').replace('Z', '');
  return (
    'INSERT INTO matches (matchday_id, home_team_id, away_team_id, venue_id, starts_at, status,' +
    ' home_sets, away_sets, created_at, updated_at)\n' +
    `  SELECT md.id, ${teamId(m.home_team)}, ${teamId(m.away_team)}, ${venueId(m.venue)},` +
    ` ${text(startsAt)}, ${text(m.status)}, ${sets(m.home_sets)}, ${sets(m.away_sets)},` +
    ' UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n' +
    `  FROM matchdays md JOIN competitions c ON c.id = md.competition_id` +
    ` WHERE ${competitionWhere(c)} AND md.number = ${m.matchday}\n` +
    `  AND NOT EXISTS (SELECT 1 FROM matches x WHERE x.matchday_id = md.id` +
    ` AND x.home_team_id = ${teamId(m.home_team)} AND x.away_team_id = ${teamId(m.away_team)});`
  );
});
writeSeed(
  'R__seed_05_matches.sql',
  [
    'Semilla de dev y staging: los partidos de matches.csv (docs/04-datos/datos-ejemplo/), con su',
    'estado y su marcador. No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: cada partido se inserta solo si su jornada no lo tiene ya.',
  ],
  matchRows,
);

// ---------- match_sets (H38) ----------
// Puntos de cada set de los partidos del club ya jugados, coherentes con su marcador; los partidos
// entre rivales se quedan sin sets (H42). matches.csv no tiene puntos por set y no se regenera
// (decidido el 2026-12-01): los puntos salen de un generador determinista con el código del
// partido como semilla, así que el fichero sale siempre igual. Un partido que ya tiene sets (o
// cuyo marcador se cambió en el panel) no se toca.
function seededRandom(code) {
  let state = 0;
  for (const char of code) state = (Math.imul(state, 31) + char.charCodeAt(0)) | 0;
  return () => {
    state = (state + 0x6d2b79f5) | 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
function setPoints(random, number) {
  const target = number === 5 ? 15 : 25;
  if (random() < 0.12) {
    const loser = target - 1 + Math.floor(random() * 4);
    return [loser + 2, loser];
  }
  return [target, Math.floor(target * 0.4) + Math.floor(random() * (target * 0.6 - 1))];
}
const matchSetRows = readCsv('matches.csv')
  .filter((m) => m.status === 'FINISHED' && m.home_sets !== '')
  .filter((m) => bool(teamByCode[m.home_team].own_club) === 'TRUE' ||
    bool(teamByCode[m.away_team].own_club) === 'TRUE')
  .map((m) => {
    const random = seededRandom(m.code);
    const home = Number(m.home_sets);
    const away = Number(m.away_sets);
    const homeWins = home > away;
    const loserSets = Math.min(home, away);
    // El perdedor gana `loserSets` de los primeros sets; el último siempre es del ganador
    const total = home + away;
    const positions = Array.from({ length: total - 1 }, (_, i) => i);
    const loserWins = new Set();
    while (loserWins.size < loserSets) {
      loserWins.add(positions[Math.floor(random() * positions.length)]);
    }
    const selects = [];
    for (let i = 0; i < total; i++) {
      const [win, lose] = setPoints(random, i + 1);
      const homeTakes = loserWins.has(i) ? !homeWins : homeWins;
      selects.push(
        `SELECT ${i + 1} AS number, ${homeTakes ? win : lose} AS home_points,` +
          ` ${homeTakes ? lose : win} AS away_points`,
      );
    }
    const c = competitionByCode[m.competition];
    return (
      'INSERT INTO match_sets (match_id, number, home_points, away_points)\n' +
      '  SELECT x.id, s.number, s.home_points, s.away_points\n' +
      `  FROM (${selects.join(' UNION ALL ')}) s\n` +
      '  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id' +
      ' JOIN competitions c ON c.id = md.competition_id\n' +
      `  WHERE ${competitionWhere(c)} AND md.number = ${m.matchday}` +
      ` AND x.home_team_id = ${teamId(m.home_team)} AND x.away_team_id = ${teamId(m.away_team)}\n` +
      `  AND x.status = 'FINISHED' AND x.home_sets = ${home} AND x.away_sets = ${away}\n` +
      '  AND NOT EXISTS (SELECT 1 FROM match_sets y WHERE y.match_id = x.id);'
    );
  });
writeSeed(
  'R__seed_11_match_sets.sql',
  [
    'Semilla de dev y staging: los puntos de cada set de los partidos del club ya jugados de',
    'matches.csv (docs/04-datos/datos-ejemplo/), coherentes con su marcador (H38). Los partidos entre',
    'rivales se quedan sin sets. No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: un partido que ya tiene sets o cuyo marcador cambió no se toca.',
  ],
  matchSetRows,
);

const datetime = (value) => (value === '' ? 'NULL' : text(value.replace('T', ' ').replace('Z', '')));

// ---------- call_ups (H44) ----------
// La convocatoria del primer partido de cada equipo del club después del corte de los datos de
// ejemplo (2026-12-20): toda la plantilla, con la fecha límite dos días antes del partido. Las
// respuestas salen del mismo generador determinista (unas asisten, otras no, el resto pendientes),
// sin cuenta que responda. Una convocatoria que ya existe no se toca: el entrenador la cambia en la
// web.
const CUTOFF = '2026-12-20';
const callUpRows = [];
const membershipRows = readCsv('team_memberships.csv');
for (const team of teamRows.filter((t) => t.own_club === 'true')) {
  const next = readCsv('matches.csv')
    .filter((m) => m.status === 'SCHEDULED' && m.starts_at > CUTOFF)
    .filter((m) => m.home_team === team.code || m.away_team === team.code)
    .sort((a, b) => a.starts_at.localeCompare(b.starts_at))[0];
  if (!next) continue;
  const c = competitionByCode[next.competition];
  const respondBy = new Date(Date.parse(next.starts_at) - 2 * 24 * 3600 * 1000).toISOString();
  const answeredAt = new Date(Date.parse(next.starts_at) - 4 * 24 * 3600 * 1000).toISOString();
  const selects = membershipRows
    .filter((r) => r.team === team.code && r.type === 'PLAYER')
    .map((m) => {
      const p = personByCode[m.person];
      const random = seededRandom(`${next.code}-${m.person}`);
      const roll = random();
      const response = roll < 0.4 ? 'ATTENDING' : roll < 0.55 ? 'NOT_ATTENDING' : 'PENDING';
      const comment =
        response === 'NOT_ATTENDING' ? (random() < 0.5 ? 'Tengo examen' : 'Estoy lesionado') : '';
      const answered = response === 'PENDING' ? 'NULL' : datetime(answeredAt);
      return (
        `SELECT ${text(p.first_name)} AS first_name, ${text(p.last_name)} AS last_name,` +
        ` ${text(p.birth_date)} AS birth_date, ${text(response)} AS response,` +
        ` ${text(comment)} AS comment, ${answered} AS responded_at`
      );
    });
  // Una sentencia por partido: o entra toda la plantilla o, si ya tiene convocatoria, nadie
  callUpRows.push(
    'INSERT INTO call_ups (match_id, team_id, person_id, response, comment, respond_by,' +
      ' responded_at, created_at, updated_at)\n' +
      `  SELECT x.id, ${teamId(team.code)}, p.id, s.response, s.comment, ${datetime(respondBy)},` +
      ' s.responded_at, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n' +
      `  FROM (${selects.join(' UNION ALL ')}) s\n` +
      '  JOIN people p ON p.first_name = s.first_name AND p.last_name = s.last_name' +
      ' AND p.birth_date <=> s.birth_date AND p.deleted_at IS NULL\n' +
      '  CROSS JOIN matches x JOIN matchdays md ON md.id = x.matchday_id' +
      ' JOIN competitions c ON c.id = md.competition_id\n' +
      `  WHERE ${competitionWhere(c)} AND md.number = ${next.matchday}` +
      ` AND x.home_team_id = ${teamId(next.home_team)} AND x.away_team_id = ${teamId(next.away_team)}\n` +
      '  AND NOT EXISTS (SELECT 1 FROM call_ups y WHERE y.match_id = x.id);',
  );
}

writeSeed(
  'R__seed_12_call_ups.sql',
  [
    'Semilla de dev y staging: la convocatoria del primer partido de cada equipo del club después del',
    'corte de los datos de ejemplo, con toda la plantilla y la fecha límite dos días antes (H44).',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: un partido que ya tiene convocatoria no se toca.',
  ],
  callUpRows,
);

// ---------- training_schedules y training_sessions (H47) ----------
// Dos franjas por equipo del club (horario fijo por categoría, en las dos instalaciones de
// venues.csv) y sus entrenamientos de toda la temporada: la hora es la del reloj de Canarias y se
// guarda en UTC (RNF-52). Un equipo que ya tiene horario no se toca, ni una franja que ya tiene
// entrenamientos: el entrenador los cambia en la web.
const TRAINING_SLOTS = {
  ALEVIN_M: { days: [1, 3], time: '16:30', minutes: 75, venue: 'MARINA' },
  ALEVIN_F: { days: [1, 3], time: '16:30', minutes: 75, venue: 'PUERTO' },
  INFANTIL_M: { days: [2, 4], time: '16:30', minutes: 90, venue: 'MARINA' },
  INFANTIL_F: { days: [2, 4], time: '16:30', minutes: 90, venue: 'PUERTO' },
  CADETE_M: { days: [2, 4], time: '18:00', minutes: 90, venue: 'MARINA' },
  CADETE_F: { days: [2, 4], time: '18:00', minutes: 90, venue: 'PUERTO' },
  JUVENIL_M: { days: [1, 3], time: '18:00', minutes: 90, venue: 'PUERTO' },
  JUVENIL_F: { days: [1, 3], time: '18:00', minutes: 90, venue: 'MARINA' },
  SENIOR_M: { days: [1, 3], time: '19:45', minutes: 105, venue: 'MARINA' },
  SENIOR_F: { days: [2, 4], time: '19:45', minutes: 105, venue: 'PUERTO' },
};
const canaryParts = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Atlantic/Canary',
  hourCycle: 'h23',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
});
/** Instante UTC de un día y una hora del reloj de Canarias. */
function canaryToUtc(date, time) {
  const guess = Date.parse(`${date}T${time}:00Z`);
  const p = Object.fromEntries(canaryParts.formatToParts(guess).map((x) => [x.type, x.value]));
  const shown = Date.parse(`${p.year}-${p.month}-${p.day}T${p.hour}:${p.minute}:00Z`);
  return new Date(guess - (shown - guess));
}
const season = readCsv('seasons.csv')[0];
const scheduleRows = [];
const sessionRows = [];
for (const team of teamRows.filter((t) => t.own_club === 'true')) {
  const slot = TRAINING_SLOTS[team.category];
  if (!slot) continue;
  const time = `${slot.time}:00`;
  const slots = slot.days.map(
    (day) =>
      `SELECT ${day} AS day_of_week, ${text(time)} AS start_time, ${slot.minutes} AS minutes`,
  );
  // Una sentencia por equipo: o entran sus dos franjas o, si ya tiene horario, ninguna
  scheduleRows.push(
    'INSERT INTO training_schedules (team_id, venue_id, day_of_week, start_time, duration_minutes,' +
      ' created_at, updated_at)\n' +
      `  SELECT t.id, ${venueId(slot.venue)}, s.day_of_week, s.start_time, s.minutes,` +
      ' UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n' +
      `  FROM (${slots.join(' UNION ALL ')}) s\n` +
      `  JOIN teams t ON t.id = ${teamId(team.code)}\n` +
      '  WHERE NOT EXISTS (SELECT 1 FROM training_schedules y WHERE y.team_id = t.id);',
  );
  for (const day of slot.days) {
    const starts = [];
    const first = new Date(`${season.start_date}T00:00:00Z`);
    const shift = (day - (first.getUTCDay() || 7) + 7) % 7;
    for (
      let d = new Date(first.getTime() + shift * 86400000);
      d.toISOString().slice(0, 10) <= season.end_date;
      d = new Date(d.getTime() + 7 * 86400000)
    ) {
      const utc = canaryToUtc(d.toISOString().slice(0, 10), slot.time).toISOString();
      starts.push(`SELECT ${datetime(utc)} AS starts_at`);
    }
    sessionRows.push(
      'INSERT INTO training_sessions (team_id, schedule_id, venue_id, starts_at, duration_minutes,' +
        ' created_at, updated_at)\n' +
        '  SELECT sch.team_id, sch.id, sch.venue_id, x.starts_at, sch.duration_minutes,' +
        ' UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n' +
        `  FROM (${starts.join(' UNION ALL ')}) x\n` +
        `  JOIN training_schedules sch ON sch.team_id = ${teamId(team.code)}` +
        ` AND sch.day_of_week = ${day} AND sch.start_time = ${text(time)}\n` +
        '  WHERE NOT EXISTS (SELECT 1 FROM training_sessions y WHERE y.schedule_id = sch.id);',
    );
  }
}
writeSeed(
  'R__seed_13_trainings.sql',
  [
    'Semilla de dev y staging: dos franjas de entrenamiento por equipo del club y sus sesiones de',
    'toda la temporada, en hora de Canarias guardada en UTC (H47, RNF-52).',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: un equipo con horario o una franja con sesiones no se tocan.',
  ],
  [...scheduleRows, ...sessionRows],
);

// ---------- attendances (H49) ----------
// La lista pasada de los entrenamientos de cada equipo del club ya hechos antes del corte de los
// datos de ejemplo (o de hoy, si la semilla se aplica antes del corte): toda la plantilla, con
// alrededor de un 90 % de asistencia y una jugadora o jugador por equipo por debajo del 70 % para
// la demo de H50. Quién falta sale de un CRC32 del nombre y la fecha (determinista en cualquier
// base); la mitad de las ausencias lleva un motivo, nunca médico (RNF-49). Un entrenamiento que ya
// tiene la lista pasada no se toca: el entrenador la corrige en la web.
const ABSENCE_REASONS = ['Viaje familiar', 'Examen', 'Trabajo', 'Asuntos familiares'];
const attendanceRows = [];
for (const team of teamRows.filter((t) => t.own_club === 'true')) {
  const players = membershipRows.filter((r) => r.team === team.code && r.type === 'PLAYER');
  if (players.length === 0 || !TRAINING_SLOTS[team.category]) continue;
  const low = Math.floor(seededRandom(`asistencia-${team.code}`)() * players.length);
  const selects = players.map((m, index) => {
    const p = personByCode[m.person];
    return (
      `SELECT ${text(p.first_name)} AS first_name, ${text(p.last_name)} AS last_name,` +
      ` ${text(p.birth_date)} AS birth_date, ${index === low ? 45 : 10} AS absent_pct`
    );
  });
  const roll = "CRC32(CONCAT(s.first_name, ' ', s.last_name, ' ', ts.starts_at))";
  attendanceRows.push(
    'INSERT INTO attendances (session_id, person_id, present, absence_reason, created_at,' +
      ' updated_at)\n' +
      `  SELECT ts.id, p.id, ${roll} % 100 >= s.absent_pct,\n` +
      `    CASE WHEN ${roll} % 100 < s.absent_pct AND ${roll} % 2 = 0` +
      ` THEN ELT(1 + (${roll} DIV 2) % ${ABSENCE_REASONS.length}, ${ABSENCE_REASONS.map(text).join(', ')})` +
      ' END,\n' +
      '    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)\n' +
      `  FROM (${selects.join(' UNION ALL ')}) s\n` +
      '  JOIN people p ON p.first_name = s.first_name AND p.last_name = s.last_name' +
      ' AND p.birth_date <=> s.birth_date AND p.deleted_at IS NULL\n' +
      `  JOIN team_memberships tm ON tm.person_id = p.id AND tm.team_id = ${teamId(team.code)}` +
      " AND tm.type = 'PLAYER'\n" +
      '  JOIN training_sessions ts ON ts.team_id = tm.team_id AND ts.cancelled = FALSE' +
      ' AND ts.attendance_taken_at IS NULL\n' +
      `    AND ts.starts_at < LEAST(${text(`${CUTOFF} 00:00:00`)}, UTC_TIMESTAMP(6));`,
  );
}
// Las sesiones con filas quedan como «lista pasada», al acabar el entrenamiento
attendanceRows.push(
  'UPDATE training_sessions ts SET ts.attendance_taken_at =' +
    ' DATE_ADD(ts.starts_at, INTERVAL ts.duration_minutes MINUTE)\n' +
    '  WHERE ts.attendance_taken_at IS NULL' +
    ' AND EXISTS (SELECT 1 FROM attendances a WHERE a.session_id = ts.id);',
);
writeSeed(
  'R__seed_14_attendances.sql',
  [
    'Semilla de dev y staging: la lista pasada de los entrenamientos de cada equipo del club ya hechos',
    'antes del corte de los datos de ejemplo, con una persona por equipo por debajo del 70 % (H49).',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: un entrenamiento con la lista pasada no se toca.',
  ],
  attendanceRows,
);

// ---------- standings (H21, H39) ----------
// Desde H39 la clasificación se calcula con los partidos al arrancar la API y con cada resultado:
// la semilla se queda sin filas (Flyway no deja quitar una migración repetible ya aplicada).
// standings.csv sigue en los datos de ejemplo para comprobar que el cálculo da lo mismo.
writeSeed(
  'R__seed_06_standings.sql',
  [
    'Semilla de dev y staging: sin filas desde H39 (#282). La clasificación ya no se escribe a mano:',
    'la calcula StandingService con los partidos al arrancar la API y con cada resultado.',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
  ],
  [],
);

// ---------- news_articles (H12) ----------
// Clave única slug: INSERT IGNORE no repite una noticia que ya esté, y una borrada en el panel no
// vuelve (su fila sigue ahí con deleted_at). La que no tiene published_at es un borrador.
const newsRows = readCsv('news_articles.csv').map(
  (n) =>
    'INSERT IGNORE INTO news_articles (title, slug, summary, content, image_url, type, featured,' +
    ' published_at, created_at, updated_at)\n' +
    `  VALUES (${text(n.title)}, ${text(n.slug)}, ${text(n.summary)}, ${text(n.content)},` +
    ` ${text(n.image_url)}, ${text(n.type)}, ${bool(n.featured)}, ${datetime(n.published_at)},` +
    ' UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));',
);
writeSeed(
  'R__seed_07_news.sql',
  [
    'Semilla de dev y staging: las noticias de news_articles.csv (docs/04-datos/datos-ejemplo/).',
    'No se edita a mano: la escribe scripts/datos-ejemplo/semillas.mjs.',
    'Es repetible e idempotente: INSERT IGNORE sobre la clave única del slug.',
  ],
  newsRows,
);
