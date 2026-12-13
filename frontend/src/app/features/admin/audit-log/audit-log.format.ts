import { STATUS_LABELS } from '../../matches/matches.models';
import { MatchResultSnapshot } from './audit-log.models';

/**
 * Un resultado del historial en lenguaje legible (boceto 22): «3-1 (25-20, 23-25, 25-18, 25-22)»,
 * «3-2 (sin puntos por set)», «0-3 · no se presentó el local», «Aplazado» o «—» si no había nada.
 */
export function formatSnapshot(snapshot: MatchResultSnapshot | null): string {
  if (snapshot === null) {
    return '—';
  }
  const score = `${snapshot.homeSets ?? 0}-${snapshot.awaySets ?? 0}`;
  switch (snapshot.status) {
    case 'FORFEITED':
      return `${score} · no se presentó el ${snapshot.homeSets === 0 ? 'local' : 'visitante'}`;
    case 'FINISHED': {
      const sets = snapshot.sets ?? [];
      return sets.length === 0
        ? `${score} (sin puntos por set)`
        : `${score} (${sets.map((set) => `${set.homePoints}-${set.awayPoints}`).join(', ')})`;
    }
    default:
      return STATUS_LABELS[snapshot.status];
  }
}
