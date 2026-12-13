// Tipos del contrato OpenAPI (etiqueta «Competiciones»). Las fechas viajan como texto ISO
// (AAAA-MM-DD).
import { TeamSummary } from '../teams/teams.models';

export interface CompetitionRequest {
  seasonId: number;
  categoryId: number;
  name: string;
  federation: string | null;
  /** Puntos que se restan por incomparecencia, de 0 a 10. */
  forfeitPenaltyPoints: number;
}

export interface Competition extends CompetitionRequest {
  id: number;
}

/** Resultado de un partido en la racha: `W` ganado, `L` perdido. */
export type FormResult = 'W' | 'L';

/**
 * Fila de la clasificación. Desde H39 la calcula la API con los resultados y nadie la edita: los
 * empatados en todos los criterios comparten `position` y llevan `tieUnresolved`.
 */
export interface Standing {
  position: number;
  team: TeamSummary;
  /** Puede ser negativo por las sanciones. */
  points: number;
  played: number;
  won: number;
  lost: number;
  setsWon: number;
  setsLost: number;
  penaltyPoints: number;
  /** Puntos de juego, solo de los partidos con puntos por set (H38). */
  gamePointsWon: number;
  gamePointsLost: number;
  tieUnresolved: boolean;
  /** Los últimos 5 resultados, el primero el más reciente (H52). */
  form: FormResult[];
}

export interface MatchdayRequest {
  competitionId: number;
  /** De 1 a 99, sin repetirse en la competición. */
  number: number;
  /** Dentro de la temporada de la competición. */
  scheduledDate: string | null;
}

export interface Matchday extends MatchdayRequest {
  id: number;
}
