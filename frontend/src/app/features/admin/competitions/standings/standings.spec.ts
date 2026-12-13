import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Category } from '../../../configuration/configuration.models';
import { TeamSummary } from '../../../teams/teams.models';
import { Competition, Standing } from '../../../competitions/competitions.models';
import { Standings } from './standings';

const CADETE_F: Category = { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 };
const LIGA: Competition = {
  id: 3,
  seasonId: 2,
  categoryId: 6,
  name: 'Liga Insular Cadete femenina',
  federation: null,
  forfeitPenaltyPoints: 1,
};
const OWN: TeamSummary = {
  id: 5,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: CADETE_F,
  seasonId: 2,
};
const ROQUE: TeamSummary = { ...OWN, id: 6, name: 'Roque Vóley', ownClub: false };

function standing(position: number, team: TeamSummary, won: number, lost: number): Standing {
  return {
    position,
    team,
    played: won + lost,
    won,
    lost,
    setsWon: won * 3,
    setsLost: lost * 3,
    penaltyPoints: 0,
    points: won * 3,
    gamePointsWon: 0,
    gamePointsLost: 0,
    tieUnresolved: false,
    form: [],
  };
}

describe('Standings', () => {
  let http: HttpTestingController;

  async function render(standings: Standing[] | null) {
    TestBed.configureTestingModule({
      imports: [Standings],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '3' }) } },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Standings);
    await fixture.whenStable();
    http.expectOne('/api/v1/competitions/3').flush(LIGA);
    await fixture.whenStable();
    const request = http.expectOne('/api/v1/competitions/3/standings');
    if (standings === null) {
      request.flush(null, { status: 500, statusText: 'Error' });
    } else {
      request.flush(standings);
    }
    await fixture.whenStable();
    fixture.detectChanges();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('enseña la clasificación calculada, sin formulario para editarla', async () => {
    const { page } = await render([standing(1, OWN, 4, 1), standing(2, ROQUE, 2, 3)]);

    expect(page.querySelector('.intro')?.textContent).toContain(
      'Se calcula sola con los resultados de los partidos',
    );
    expect(page.querySelector('.intro a')?.getAttribute('href')).toBe('/gestion/partidos');
    expect(page.querySelector('cv-standings-table')).not.toBeNull();
    expect(
      Array.from(page.querySelectorAll('tbody .name')).map((name) => name.textContent),
    ).toEqual(['Los Chicharros V.C.', 'Roque Vóley']);
    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('input')).toBeNull();
    expect(page.querySelector('button[type="submit"]')).toBeNull();
  });

  it('sin partidos todavía, explica cuándo aparece la tabla', async () => {
    const { page } = await render([]);

    expect(page.querySelector('cv-standings-table')).toBeNull();
    expect(page.textContent).toContain('Todavía no hay partidos en esta competición');
  });

  it('avisa si la API falla', async () => {
    const { page } = await render(null);

    expect(page.textContent).toContain('No se ha podido cargar la clasificación.');
  });
});
