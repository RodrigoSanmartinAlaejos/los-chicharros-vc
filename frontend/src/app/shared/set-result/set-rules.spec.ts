import { shortTeamName } from './set-result-form';
import { formatSets, setError } from './set-rules';

describe('setError', () => {
  it('acepta los sets válidos, también los que pasan de 25 o de 15 con 2 de diferencia', () => {
    for (const [number, home, away] of [
      [1, 25, 23],
      [2, 0, 25],
      [3, 26, 24],
      [5, 15, 13],
      [5, 17, 15],
    ]) {
      expect(setError(number, home, away)).toBeNull();
    }
  });

  it('explica qué falla en un set imposible', () => {
    expect(setError(3, 25, 24)).toBe('Un set se gana con 2 puntos de ventaja.');
    expect(setError(1, 24, 20)).toBe('Un set se gana al llegar a 25.');
    expect(setError(2, 26, 20)).toBe('Pasado de 25, el set acaba con 2 puntos de diferencia.');
    expect(setError(5, 25, 20)).toContain('El quinto set se juega a 15');
  });
});

describe('formatSets y shortTeamName', () => {
  it('escribe los sets y acorta el nombre de los equipos', () => {
    expect(
      formatSets([
        { homePoints: 25, awayPoints: 20 },
        { homePoints: 23, awayPoints: 25 },
      ]),
    ).toBe('25-20, 23-25');
    expect(formatSets([])).toBe('');
    expect(shortTeamName('Los Chicharros V.C.')).toBe('Chicharros');
    expect(shortTeamName('CV Alisios Cadete F.')).toBe('Alisios');
    expect(shortTeamName('Club Voleibol Tabaiba')).toBe('Tabaiba');
    expect(shortTeamName('Roque Vóley')).toBe('Roque');
  });
});
