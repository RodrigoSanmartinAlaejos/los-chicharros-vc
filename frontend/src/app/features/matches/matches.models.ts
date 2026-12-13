// Tipos del contrato OpenAPI (etiqueta «Partidos»). Las fechas con hora viajan en UTC (ISO 8601).
import { Venue } from '../configuration/configuration.models';
import { TeamSummary } from '../teams/teams.models';

export type MatchStatus =
  'SCHEDULED' | 'IN_PROGRESS' | 'FINISHED' | 'POSTPONED' | 'CANCELLED' | 'FORFEITED';

export const STATUS_LABELS: Record<MatchStatus, string> = {
  SCHEDULED: 'Programado',
  IN_PROGRESS: 'En juego',
  FINISHED: 'Finalizado',
  POSTPONED: 'Aplazado',
  CANCELLED: 'Cancelado',
  FORFEITED: 'Incomparecencia',
};

export interface MatchRequest {
  matchdayId: number;
  homeTeamId: number;
  /** Distinto del local. */
  awayTeamId: number;
  /** Solo si se juega en un pabellón del club. */
  venueId: number | null;
  startsAt: string;
}

/** Aplazar, cancelar o volver a programar; el resultado va en `MatchResultRequest` (H38). */
export interface MatchPatchRequest {
  status?: MatchStatus;
  startsAt?: string;
}

/** Puntos de un set (contrato, `SetScore`). */
export interface SetScore {
  number: number;
  homePoints: number;
  awayPoints: number;
}

/**
 * Resultado de un partido (contrato, `MatchResultRequest`): el marcador sale de los sets. Entre
 * dos rivales basta el marcador, sin sets (H42).
 */
export interface MatchResultRequest {
  sets?: SetScore[];
  homeSets?: number | null;
  awaySets?: number | null;
}

/** Incomparecencia (contrato, `ForfeitRequest`, H41): el local o el visitante. */
export interface ForfeitRequest {
  forfeitedTeamId: number;
}

export interface Match {
  id: number;
  matchdayId: number;
  matchdayNumber: number;
  competitionId: number;
  homeTeam: TeamSummary;
  awayTeam: TeamSummary;
  venue: Venue | null;
  startsAt: string;
  status: MatchStatus;
  homeSets: number | null;
  awaySets: number | null;
  /** Puntos de cada set; vacía si el partido no los tiene (H38). */
  sets: SetScore[];
  /** Equipo que no se presentó, si el estado es `FORFEITED` (H41). */
  forfeitedTeamId: number | null;
}

/** Jornada con sus partidos, como la devuelve `GET /competitions/{id}/matchdays`. */
export interface MatchdaySchedule {
  id: number;
  competitionId: number;
  number: number;
  scheduledDate: string | null;
  matches: Match[];
}
