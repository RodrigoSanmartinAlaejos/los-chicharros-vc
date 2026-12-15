import { APIRequestContext } from '@playwright/test';
import { Api, demoCredentials, expect } from './fixtures';

/**
 * Datos de los E2E de la fase 3 (T23): una liga de prueba con el equipo del entrenador de demo
 * (juvenil masculino) y un rival nuevo, creada por la API del administrador y borrada al acabar.
 * Cada test crea la suya, así que pueden ir en paralelo sin tocar los partidos de la semilla.
 */
export interface Named {
  id: number;
  name: string;
}

export interface Team extends Named {
  category: Named;
}

export interface League {
  /** El equipo que entrena la cuenta de demo `entrenador`. */
  coachTeam: Team;
  /** Un rival nuevo, con un nombre único para encontrar sus partidos en las listas. */
  rival: Team;
  competition: Named;
  matchday: Named;
}

/** Hoy en Canarias, `AAAA-MM-DD` (las jornadas van por días del club). */
export function clubToday(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Atlantic/Canary' }).format(new Date());
}

/** El equipo de esta temporada que entrena la cuenta de demo `entrenador`. */
export async function coachTeam(request: APIRequestContext): Promise<Team> {
  const login = await request.post('/api/v1/auth/login', { data: demoCredentials('entrenador') });
  expect(login.status(), 'login del entrenador').toBe(200);
  const { accessToken } = (await login.json()) as { accessToken: string };
  const response = await request.get('/api/v1/me/teams', {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  const teams = (await response.json()) as { team: Team; type: string; mine: boolean }[];
  const coached = teams.find((t) => t.mine && t.type === 'COACH');
  expect(coached, 'el entrenador de demo entrena un equipo').toBeDefined();
  return coached!.team;
}

/** Liga nueva de la temporada activa con el equipo del entrenador, un rival y la jornada 1. */
export async function league(api: Api, request: APIRequestContext): Promise<League> {
  const season = (await api.get<(Named & { active: boolean })[]>('/seasons')).find((s) => s.active);
  expect(season, 'temporada activa en la semilla').toBeDefined();
  const team = await coachTeam(request);
  const stamp = `${Date.now()}-${Math.floor(Math.random() * 1000)}`;

  const rival = await api.post<Team>('/teams', {
    seasonId: season!.id,
    categoryId: team.category.id,
    name: `Rival E2E ${stamp}`,
    ownClub: false,
  });
  api.cleanup(`/teams/${rival.id}`);
  const competition = await api.post<Named>('/competitions', {
    seasonId: season!.id,
    categoryId: team.category.id,
    name: `Liga E2E ${stamp}`,
  });
  api.cleanup(`/competitions/${competition.id}`);
  const matchday = await api.post<Named>('/matchdays', {
    competitionId: competition.id,
    number: 1,
    scheduledDate: clubToday(),
  });
  return { coachTeam: team, rival, competition, matchday };
}

/** Partido de la liga entre el equipo del entrenador (local) y el rival; se borra al acabar. */
export async function match(api: Api, liga: League, startsAt: Date): Promise<Named> {
  const created = await api.post<Named>('/matches', {
    matchdayId: liga.matchday.id,
    homeTeamId: liga.coachTeam.id,
    awayTeamId: liga.rival.id,
    startsAt: startsAt.toISOString(),
  });
  api.cleanup(`/matches/${created.id}`);
  return created;
}

/** Un 3-1 del local, set a set (H38). */
export const SETS_31: [number, number][] = [
  [25, 20],
  [23, 25],
  [25, 18],
  [25, 22],
];

/** El mismo partido, ganado por el visitante 1-3. */
export const SETS_13: [number, number][] = [
  [20, 25],
  [25, 23],
  [18, 25],
  [22, 25],
];

export const MINUTE = 60 * 1000;
export const HOUR = 60 * MINUTE;
export const DAY = 24 * HOUR;
