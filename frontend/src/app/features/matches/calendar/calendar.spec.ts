import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RESPONSE_INIT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, convertToParamMap, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { clubToday } from '../../../shared/club-time';
import { Category } from '../../configuration/configuration.models';
import { TeamSummary } from '../../teams/teams.models';
import { Match } from '../matches.models';
import { Calendar, groupByDay, parseFilters } from './calendar';

const CADETE_F: Category = { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 };
const ALEVIN_M: Category = { id: 1, name: 'Alevín', gender: 'MALE', sortOrder: 1 };

function team(id: number, name: string, category: Category, ownClub = false): TeamSummary {
  return { id, name, ownClub, crestUrl: null, category, seasonId: 1 };
}

const OWN = team(33, 'Los Chicharros V.C.', CADETE_F, true);

function match(id: number, startsAt: string, overrides: Partial<Match> = {}): Match {
  return {
    id,
    matchdayId: 5,
    matchdayNumber: 5,
    competitionId: 1,
    homeTeam: OWN,
    awayTeam: team(90, 'Vóley Barlovento', CADETE_F),
    venue: { id: 1, name: 'Pabellón del Puerto', address: '', latitude: null, longitude: null },
    startsAt,
    status: 'SCHEDULED',
    homeSets: null,
    awaySets: null,
    sets: [],
    forfeitedTeamId: null,
    ...overrides,
  };
}

function apiPage(content: Match[], page = 0, totalElements = content.length) {
  return { content, page, size: 20, totalElements, totalPages: Math.ceil(totalElements / 20) };
}

describe('parseFilters y groupByDay', () => {
  it('lee los filtros de la URL e ignora lo que no es un id', () => {
    expect(parseFilters(convertToParamMap({ equipo: '33', pabellon: '1' }))).toEqual({
      teamId: 33,
      venueId: 1,
    });
    expect(parseFilters(convertToParamMap({ equipo: 'abc', pabellon: '0' }))).toEqual({
      teamId: null,
      venueId: null,
    });
  });

  it('agrupa por día del club', () => {
    const days = groupByDay([
      match(1, '2026-11-21T10:00:00Z'),
      match(2, '2026-11-21T17:30:00Z'),
      match(3, '2026-11-22T11:00:00Z'),
    ]);
    expect(days.map((d) => [d.label, d.matches.map((m) => m.id)])).toEqual([
      ['Sábado 21 de noviembre', [1, 2]],
      ['Domingo 22 de noviembre', [3]],
    ]);
  });
});

describe('Calendar', () => {
  let http: HttpTestingController;
  let response: { status?: number };

  async function open(url: string) {
    response = {};
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'calendario', component: Calendar }]),
        { provide: RESPONSE_INIT, useValue: response },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    // Los filtros: equipos de la temporada activa y pabellones
    http
      .expectOne('/api/v1/seasons')
      .flush([{ id: 1, name: '2026-27', startDate: '', endDate: '', active: true }]);
    http
      .expectOne((r) => r.url === '/api/v1/teams')
      .flush([OWN, team(1, 'Los Chicharros V.C.', ALEVIN_M, true)]);
    http.expectOne('/api/v1/venues').flush([
      { id: 1, name: 'Pabellón del Puerto', address: '', latitude: null, longitude: null },
      { id: 2, name: 'Polideportivo La Marina', address: '', latitude: null, longitude: null },
    ]);
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  function expectCalendar(params: Record<string, string | null>) {
    const request = http.expectOne((r) => r.url === '/api/v1/matches');
    for (const [key, value] of Object.entries(params)) {
      expect(request.request.params.get(key)).toBe(value);
    }
    return request;
  }

  afterEach(() => http.verify());

  it('enseña los próximos partidos del club agrupados por día, con su estado', async () => {
    const { harness, page } = await open('/calendario');
    expectCalendar({
      ownClub: 'true',
      from: clubToday(),
      sort: 'startsAt,asc',
      page: '0',
      size: '20',
      teamId: null,
      venueId: null,
    }).flush(
      apiPage([
        match(1, '2026-11-21T10:00:00Z'),
        match(2, '2026-11-22T12:30:00Z', { status: 'POSTPONED' }),
        match(3, '2026-11-22T18:00:00Z', {
          status: 'FINISHED',
          homeSets: 3,
          awaySets: 1,
          venue: null,
          homeTeam: team(91, 'CV Malpaís', CADETE_F),
          awayTeam: OWN,
        }),
      ]),
    );
    harness.detectChanges();

    expect(Array.from(page.querySelectorAll('h2')).map((h) => h.textContent)).toEqual([
      'Sábado 21 de noviembre',
      'Domingo 22 de noviembre',
    ]);
    const items = page.querySelectorAll('cv-match-item');
    expect(items).toHaveLength(3);
    expect(items[0].textContent).toContain('Cadete femenina · J5');
    expect(items[0].textContent).toContain('Pabellón del Puerto');
    expect(items[1].querySelector('.badge--warning')?.textContent).toBe('Aplazado');
    expect(items[2].textContent).toContain('Fuera de casa');
    expect(items[2].querySelector('.fixture__result')?.textContent).toBe('Resultado: 3-1');

    // Filtros con los equipos del club por categoría y los pabellones
    const teamOptions = Array.from(page.querySelectorAll('#calendar-team option'));
    expect(teamOptions.map((o) => o.textContent?.trim())).toEqual([
      'Todos los equipos',
      'Alevín masculina',
      'Cadete femenina',
    ]);
    expect(page.querySelectorAll('#calendar-venue option')).toHaveLength(3);
    expect(page.querySelector('.more')).toBeNull();
  });

  it('filtra por equipo y pabellón desde la URL y al elegir en los filtros', async () => {
    const { harness, page } = await open('/calendario?equipo=33');
    expectCalendar({ teamId: '33', venueId: null }).flush(
      apiPage([match(1, '2026-11-21T10:00:00Z')]),
    );
    harness.detectChanges();
    expect((page.querySelector('#calendar-team') as HTMLSelectElement).value).toBe('33');

    const venue = page.querySelector('#calendar-venue') as HTMLSelectElement;
    venue.value = '2';
    venue.dispatchEvent(new Event('change'));
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/calendario?equipo=33&pabellon=2');
    expectCalendar({ teamId: '33', venueId: '2' }).flush(apiPage([]));
    harness.detectChanges();

    expect(page.textContent).toContain('No hay partidos próximos con estos filtros.');
    const reset = page.querySelector('.state a') as HTMLAnchorElement;
    expect(reset.getAttribute('href')).toBe('/calendario');
  });

  it('trae más partidos con «Ver más partidos»', async () => {
    const { harness, page } = await open('/calendario');
    const first = Array.from({ length: 20 }, (_, i) =>
      match(i + 1, `2026-11-${String(10 + Math.floor(i / 4)).padStart(2, '0')}T10:00:00Z`),
    );
    expectCalendar({ page: '0' }).flush(apiPage(first, 0, 23));
    harness.detectChanges();

    const button = page.querySelector('.more button') as HTMLButtonElement;
    expect(button.textContent?.trim()).toBe('Ver más partidos');
    button.click();
    harness.detectChanges();
    expect(button.disabled).toBe(true);
    expectCalendar({ page: '1' }).flush(
      apiPage([match(21, '2026-12-01T10:00:00Z'), match(22, '2026-12-01T12:00:00Z')], 1, 23),
    );
    harness.detectChanges();

    expect(page.querySelectorAll('cv-match-item')).toHaveLength(22);
    expect(page.querySelector('.more')).toBeNull();
  });

  it('avisa si no hay partidos o si la API falla', async () => {
    const { harness, page } = await open('/calendario');
    expectCalendar({}).flush({}, { status: 500, statusText: 'Server Error' });
    harness.detectChanges();

    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'No se han podido cargar los partidos.',
    );
    expect(response.status).toBe(503);
  });
});
