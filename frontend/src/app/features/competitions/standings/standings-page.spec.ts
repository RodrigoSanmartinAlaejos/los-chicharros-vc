import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RESPONSE_INIT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Category } from '../../configuration/configuration.models';
import { Match, MatchdaySchedule } from '../../matches/matches.models';
import { TeamSummary } from '../../teams/teams.models';
import { Competition, Standing } from '../competitions.models';
import { StandingsPage } from './standings-page';

const CADETE_F: Category = { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 };

const COMPETITIONS: Competition[] = [
  {
    id: 1,
    seasonId: 1,
    categoryId: 1,
    name: 'Liga Insular Alevín masculina',
    federation: null,
    forfeitPenaltyPoints: 1,
  },
  {
    id: 6,
    seasonId: 1,
    categoryId: 6,
    name: 'Liga Insular Cadete femenina',
    federation: null,
    forfeitPenaltyPoints: 1,
  },
];

function team(id: number, name: string, ownClub = false): TeamSummary {
  return { id, name, ownClub, crestUrl: null, category: CADETE_F, seasonId: 1 };
}

const OWN = team(33, 'Los Chicharros V.C.', true);
const ALISIOS = team(34, 'Club Voleibol Alisios');

function row(position: number, t: TeamSummary, points: number, penaltyPoints = 0): Standing {
  return {
    position,
    team: t,
    points,
    played: 5,
    won: 4,
    lost: 1,
    setsWon: 14,
    setsLost: 6,
    penaltyPoints,
    gamePointsWon: 0,
    gamePointsLost: 0,
    tieUnresolved: false,
    form: [],
  };
}

function match(id: number, overrides: Partial<Match> = {}): Match {
  return {
    id,
    matchdayId: 1,
    matchdayNumber: 1,
    competitionId: 6,
    homeTeam: OWN,
    awayTeam: ALISIOS,
    venue: { id: 1, name: 'Pabellón del Puerto', address: '', latitude: null, longitude: null },
    startsAt: '2026-11-14T17:30:00Z',
    status: 'FINISHED',
    homeSets: 3,
    awaySets: 2,
    sets: [],
    forfeitedTeamId: null,
    ...overrides,
  };
}

function matchday(number: number, matches: Match[]): MatchdaySchedule {
  return { id: number, competitionId: 6, number, scheduledDate: null, matches };
}

const MATCHDAYS = [
  matchday(4, [match(40, { homeSets: 3, awaySets: 0 })]),
  matchday(5, [match(50), match(51, { status: 'POSTPONED', homeSets: null, awaySets: null })]),
  matchday(6, [
    match(60, {
      status: 'SCHEDULED',
      homeSets: null,
      awaySets: null,
      startsAt: '2026-11-21T17:30:00Z',
    }),
  ]),
];

/** Las celdas de una fila separadas por un espacio. */
/** El texto de cada celda; del equipo, su nombre (en el móvil es un botón y se repetiría). */
function cells(row: Element): string {
  return Array.from(row.querySelectorAll('th, td'))
    .map((cell) => (cell.querySelector('.name') ?? cell).textContent?.trim())
    .filter(Boolean)
    .join(' ');
}

describe('StandingsPage', () => {
  let http: HttpTestingController;
  let response: { status?: number };

  async function open(url: string) {
    response = {};
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'clasificacion', component: StandingsPage },
          { path: 'clasificacion/:id', component: StandingsPage },
        ]),
        { provide: RESPONSE_INIT, useValue: response },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    http.expectOne('/api/v1/competitions').flush(COMPETITIONS);
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  function respond(id: number, standings: Standing[], matchdays = MATCHDAYS) {
    http.expectOne(`/api/v1/competitions/${id}/standings`).flush(standings);
    http.expectOne(`/api/v1/competitions/${id}/matchdays`).flush(matchdays);
  }

  afterEach(() => http.verify());

  it('enseña la tabla con la fila del club y la última jornada jugada', async () => {
    const { harness, page } = await open('/clasificacion/6');
    respond(6, [row(1, OWN, 13), row(2, ALISIOS, 11)]);
    harness.detectChanges();

    expect((page.querySelector('#standings-competition') as HTMLSelectElement).value).toBe('6');
    const rows = Array.from(page.querySelectorAll('tbody tr'));
    expect(rows[0].classList).toContain('own');
    expect(cells(rows[0])).toBe('1 Los Chicharros V.C. 13 5 4 1 14-6');
    // Sin sanciones ni empates, sin insignias
    expect(page.querySelector('.badge--error')).toBeNull();
    expect(page.querySelector('.tie')).toBeNull();

    expect(page.querySelector('#standings-matchday')?.textContent).toBe('Jornada 5');
    const results = Array.from(page.querySelectorAll('.result'));
    expect(results[0].textContent?.replace(/\s+/g, ' ')).toContain('14 nov · Pabellón del Puerto');
    expect(
      results[0].querySelector('.result__score')?.textContent?.replace(/\s+/g, ' ').trim(),
    ).toBe('Resultado: 3 2');
    expect(results[1].querySelector('.badge--warning')?.textContent).toBe('Aplazado');
    expect(page.querySelector('.matchday__nav a')?.getAttribute('href')).toBe(
      '/clasificacion/6?jornada=4',
    );
    expect(TestBed.inject(Title).getTitle()).toBe(
      'Clasificación de Liga Insular Cadete femenina · Los Chicharros V.C.',
    );
  });

  it('cambia de jornada por la URL y de competición con el selector', async () => {
    const { harness, page } = await open('/clasificacion/6?jornada=6');
    respond(6, [row(1, OWN, 13)]);
    harness.detectChanges();

    expect(page.querySelector('#standings-matchday')?.textContent).toBe('Jornada 6');
    expect(page.querySelector('.result__time')?.textContent).toBe('17:30');
    expect(page.querySelector('.matchday__nav')?.textContent).not.toContain('J7');

    const select = page.querySelector('#standings-competition') as HTMLSelectElement;
    select.value = '1';
    select.dispatchEvent(new Event('change'));
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/clasificacion/1');
    // La lista de competiciones ya está: solo se pide la nueva
    respond(1, [row(1, team(1, 'Los Chicharros V.C.', true), 3)], []);
    harness.detectChanges();
    expect(page.querySelector('#standings-matchday')).toBeNull();
  });

  it('sin tabla todavía, enseña los equipos con todo a cero; con sanción, junto al nombre', async () => {
    const { harness, page } = await open('/clasificacion');
    respond(1, [], []);
    const teams = http.expectOne((r) => r.url === '/api/v1/teams');
    expect(teams.request.params.get('seasonId')).toBe('1');
    expect(teams.request.params.get('categoryId')).toBe('1');
    teams.flush([team(2, 'Roque Vóley'), team(1, 'Los Chicharros V.C.', true)]);
    harness.detectChanges();

    const rows = Array.from(page.querySelectorAll('tbody tr')).map(cells);
    expect(rows).toEqual(['1 Los Chicharros V.C. 0 0 0 0 0-0', '2 Roque Vóley 0 0 0 0 0-0']);

    // Otra ruta (de `/clasificacion` a `/clasificacion/:id`): la página se crea de nuevo
    await harness.navigateByUrl('/clasificacion/6');
    http.expectOne('/api/v1/competitions').flush(COMPETITIONS);
    respond(6, [row(1, OWN, 13), row(2, ALISIOS, 10, 1)]);
    harness.detectChanges();
    const detail = harness.routeNativeElement as HTMLElement;
    expect(detail.querySelectorAll('tbody tr')[1].querySelector('.badge--error')?.textContent).toBe(
      'Sanción: −1',
    );
  });

  it('responde 404 a una competición que no es de esta temporada', async () => {
    const { harness, page } = await open('/clasificacion/99');
    harness.detectChanges();

    expect(page.textContent).toContain('Esta competición no existe');
    expect(response.status).toBe(404);
  });

  it('avisa si la API falla', async () => {
    const { harness, page } = await open('/clasificacion/6');
    http.expectOne('/api/v1/competitions/6/standings').flush({}, { status: 500, statusText: 'x' });
    // La otra petición de la página se cancela al fallar la primera
    expect(http.expectOne('/api/v1/competitions/6/matchdays').cancelled).toBe(true);
    harness.detectChanges();

    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'No se ha podido cargar la clasificación.',
    );
    expect(response.status).toBe(503);
  });
});
