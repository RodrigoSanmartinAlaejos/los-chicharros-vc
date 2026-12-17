// Reglas del set (H38, RNF-48), las mismas que comprueba la API en SetRules: los sets 1 a 4 se
// ganan a 25 y el quinto a 15, con 2 de ventaja; pasada esa cifra, el set acaba con exactamente 2
// de diferencia. Aquí solo sirven para avisar antes de enviar: la API decide.

/** Sets que hay que ganar para ganar el partido. */
export const SETS_TO_WIN = 3;

/** Qué falla en un set, o `null` si es válido. */
export function setError(number: number, home: number, away: number): string | null {
  const target = number === 5 ? 15 : 25;
  const winner = Math.max(home, away);
  const loser = Math.min(home, away);
  if (winner - loser < 2) {
    return 'Un set se gana con 2 puntos de ventaja.';
  }
  if (winner < target) {
    return number === 5
      ? 'El quinto set se gana al llegar a 15.'
      : 'Un set se gana al llegar a 25.';
  }
  if (winner > target && winner - loser !== 2) {
    return number === 5
      ? 'El quinto set se juega a 15: pasado de 15, acaba con 2 puntos de diferencia.'
      : 'Pasado de 25, el set acaba con 2 puntos de diferencia.';
  }
  return null;
}

/** «25-20, 23-25, 25-18» para los sets de un partido. */
export function formatSets(sets: readonly { homePoints: number; awayPoints: number }[]): string {
  return sets.map((set) => `${set.homePoints}-${set.awayPoints}`).join(', ');
}
