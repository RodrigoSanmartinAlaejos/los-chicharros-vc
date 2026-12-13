import { MatchStatus, SetScore } from '../../matches/matches.models';

/** Tipo de registro del historial (contrato, `AuditEntityType`). */
export type AuditEntityType = 'MATCH';

/** Qué cambio se hizo (contrato, `AuditAction`). */
export type AuditAction = 'RESULT_ENTERED' | 'RESULT_CORRECTED' | 'FORFEIT_RECORDED';

export const ACTION_LABELS: Record<AuditAction, string> = {
  RESULT_ENTERED: 'Introducido',
  RESULT_CORRECTED: 'Corregido',
  FORFEIT_RECORDED: 'Incomparecencia',
};

/** El resultado de un partido en un momento (contrato, `MatchResultSnapshot`). */
export interface MatchResultSnapshot {
  status: MatchStatus;
  homeSets: number | null;
  awaySets: number | null;
  sets?: SetScore[];
  forfeitedTeamId: number | null;
}

/** Una entrada del historial (contrato, `AuditLogEntry`, H43). */
export interface AuditLogEntry {
  id: number;
  entityType: AuditEntityType;
  entityId: number;
  /** Qué registro es, legible: «Cadete F. · Los Chicharros V.C. - Roque Vóley · jornada 3». */
  summary: string | null;
  action: AuditAction;
  oldValue: MatchResultSnapshot | null;
  newValue: MatchResultSnapshot;
  /** Nombre público de la cuenta, su email o «Persona eliminada». */
  changedBy: string;
  changedAt: string;
}

export interface AuditLogFilters {
  entityId: number | null;
  action: AuditAction | null;
}
