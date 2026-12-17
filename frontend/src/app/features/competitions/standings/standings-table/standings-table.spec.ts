import { TestBed } from '@angular/core/testing';
import { Category } from '../../../configuration/configuration.models';
import { TeamSummary } from '../../../teams/teams.models';
import { Standing } from '../../competitions.models';
import { StandingsTable } from './standings-table';

const CADETE_F: Category = { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 };

function team(id: number, name: string, ownClub = false): TeamSummary {
  return { id, name, ownClub, crestUrl: null, category: CADETE_F, seasonId: 2 };
}

function standing(position: number, t: TeamSummary, extra: Partial<Standing> = {}): Standing {
  return {
    position,
    team: t,
    points: 22,
    played: 12,
    won: 7,
    lost: 5,
    setsWon: 26,
    setsLost: 20,
    penaltyPoints: 0,
    gamePointsWon: 0,
    gamePointsLost: 0,
    tieUnresolved: false,
    form: [],
    ...extra,
  };
}

describe('StandingsTable', () => {
  function render(standings: Standing[]) {
    TestBed.configureTestingModule({ imports: [StandingsTable] });
    const fixture = TestBed.createComponent(StandingsTable);
    fixture.componentRef.setInput('standings', standings);
    fixture.componentRef.setInput('competition', 'Liga Insular Cadete femenina');
    fixture.detectChanges();
    return { fixture, table: fixture.nativeElement as HTMLElement };
  }

  it('marca los empatados en todo y avisa de que los resuelve la federación', () => {
    const { table } = render([
      standing(1, team(1, 'Vóley Barlovento'), { points: 31 }),
      standing(2, team(2, 'Club Voleibol Tabaiba'), { tieUnresolved: true }),
      standing(2, team(3, 'Roque Vóley'), { tieUnresolved: true }),
      standing(4, team(4, 'Atlántico Norte Vóley'), { points: 8, penaltyPoints: 1 }),
    ]);

    const rows = Array.from(table.querySelectorAll('tbody tr'));
    expect(rows.map((row) => row.querySelector('td')?.textContent)).toEqual(['1', '2', '2', '4']);
    expect(rows[1].querySelector('.badge--warning')?.textContent).toBe('Empate');
    expect(rows[0].querySelector('.badge--warning')).toBeNull();
    expect(rows[3].querySelector('.badge--error')?.textContent).toBe('Sanción: −1');
    expect(table.querySelector('.tie')?.textContent?.replace(/\s+/g, ' ').trim()).toBe(
      'Club Voleibol Tabaiba y Roque Vóley empatan en todos los criterios: empate pendiente de' +
        ' resolver por la federación.',
    );
    expect(table.querySelector('caption')?.textContent?.trim()).toBe(
      'Clasificación de Liga Insular Cadete femenina',
    );
  });

  it('une tres empatados con comas y una «y»', () => {
    const tied = { tieUnresolved: true };
    const { table } = render([
      standing(1, team(1, 'Anaga Vóley'), tied),
      standing(1, team(2, 'Los Chicharros V.C.', true), tied),
      standing(1, team(3, 'Roque Vóley'), tied),
    ]);

    expect(table.querySelector('.tie')?.textContent).toContain(
      'Anaga Vóley, Los Chicharros V.C. y Roque Vóley empatan',
    );
    expect(table.querySelector('tbody tr')?.classList).not.toContain('own');
    expect(table.querySelectorAll('tbody tr')[1].classList).toContain('own');
  });

  it('despliega en el móvil los sets y los puntos del equipo que se toca', () => {
    const { fixture, table } = render([
      standing(1, team(1, 'Vóley Barlovento'), { gamePointsWon: 612, gamePointsLost: 540 }),
      standing(2, team(2, 'Roque Vóley')),
    ]);
    const toggle = table.querySelector('.toggle') as HTMLButtonElement;
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(table.querySelector('.detail')).toBeNull();

    toggle.click();
    fixture.detectChanges();

    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    const detail = table.querySelector('.detail') as HTMLElement;
    expect(detail.id).toBe(toggle.getAttribute('aria-controls'));
    const pairs = Array.from(detail.querySelectorAll('dl > div')).map(
      (pair) =>
        `${pair.querySelector('dt')?.textContent}: ${pair.querySelector('dd')?.textContent}`,
    );
    expect(pairs).toEqual([
      'Sets: 26 a favor, 20 en contra',
      'Puntos: 612 a favor, 540 en contra',
      'Perdidos: 5',
    ]);

    toggle.click();
    fixture.detectChanges();
    expect(table.querySelector('.detail')).toBeNull();
  });

  it('enseña la racha de cada equipo en su columna (H52)', () => {
    const { table } = render([
      standing(1, team(1, 'Vóley Barlovento'), { form: ['W', 'W', 'W', 'W', 'L'] }),
      standing(2, team(2, 'Roque Vóley'), { form: [] }),
    ]);

    expect(table.querySelector('thead')?.textContent).toContain('Racha');
    const rows = table.querySelectorAll('tbody tr');
    expect(
      Array.from(rows[0].querySelectorAll('.streak-col .result')).map((chip) => chip.textContent),
    ).toEqual(['G', 'G', 'G', 'G', 'P']);
    expect(rows[1].querySelector('.streak-col .streak')).toBeNull();
  });

  it('enseña los puntos de juego solo cuando hay (desde H38)', () => {
    const { fixture, table } = render([standing(1, team(1, 'Roque Vóley'))]);
    expect(table.querySelector('abbr[title="Puntos de juego a favor y en contra"]')).toBeNull();
    expect(table.querySelector('.tie')).toBeNull();

    (table.querySelector('.toggle') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(Array.from(table.querySelectorAll('.detail dt')).map((dt) => dt.textContent)).toEqual([
      'Sets',
      'Perdidos',
    ]);
  });
});
