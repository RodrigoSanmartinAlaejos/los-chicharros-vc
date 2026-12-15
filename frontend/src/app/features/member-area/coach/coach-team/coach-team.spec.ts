import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Match } from '../../../matches/matches.models';
import { Team, TeamSummary } from '../../../teams/teams.models';
import { PrivateRosterEntry } from '../coach.api';
import { CoachTeam } from './coach-team';

const CADETE: Team = {
  id: 41,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 5, name: 'Cadete', gender: 'FEMALE', sortOrder: 5 },
  seasonId: 1,
  players: [],
  coaches: [],
};

const ROSTER: PrivateRosterEntry[] = [
  {
    membershipId: 301,
    person: {
      id: 11,
      firstName: 'Lucía',
      lastName: 'Martín Díaz',
      birthDate: '2012-03-14',
      phone: null,
      photoUrl: null,
      imageConsent: true,
    },
    type: 'PLAYER',
    shirtNumber: 1,
    position: 'colocador',
    guardians: [{ fullName: 'Ana Martín Rojas', relationship: 'MOTHER', phone: '612 345 678' }],
  },
  {
    membershipId: 302,
    person: {
      id: 12,
      firstName: 'Ainhoa',
      lastName: 'Pérez Rojas',
      birthDate: '2004-05-02',
      phone: '622 118 904',
      photoUrl: null,
      imageConsent: true,
    },
    type: 'PLAYER',
    shirtNumber: 7,
    position: 'opuesto',
    guardians: [],
  },
  {
    membershipId: 303,
    person: {
      id: 13,
      firstName: 'Marta',
      lastName: 'León Pérez',
      birthDate: null,
      phone: '612 000 111',
      photoUrl: null,
      imageConsent: true,
    },
    type: 'COACH',
    shirtNumber: null,
    position: null,
    guardians: [],
  },
];

const OWN: TeamSummary = {
  id: 41,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: CADETE.category,
  seasonId: 1,
};
const ALISIOS: TeamSummary = { ...OWN, id: 42, name: 'CV Alisios', ownClub: false };

function match(id: number, startsAt: string, overrides: Partial<Match> = {}): Match {
  return {
    id,
    matchdayId: 1,
    matchdayNumber: 9,
    competitionId: 3,
    homeTeam: OWN,
    awayTeam: ALISIOS,
    venue: null,
    startsAt,
    status: 'SCHEDULED',
    homeSets: null,
    awaySets: null,
    sets: [],
    forfeitedTeamId: null,
    ...overrides,
  };
}

const page = (content: Match[]) => ({
  content,
  page: 0,
  size: 10,
  totalElements: content.length,
  totalPages: 1,
});

describe('CoachTeam', () => {
  let http: HttpTestingController;

  async function render(
    roster: () => void = () => http.expectOne('/api/v1/teams/41/roster').flush(ROSTER),
  ) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'mi-area/equipos/:id', component: CoachTeam }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    const navigation = harness.navigateByUrl('/mi-area/equipos/41');
    await new Promise((resolve) => setTimeout(resolve));
    http.expectOne('/api/v1/teams/41').flush(CADETE);
    http
      .expectOne('/api/v1/seasons')
      .flush([
        { id: 1, name: '2026-27', startDate: '2026-09-01', endDate: '2027-06-30', active: true },
      ]);
    http
      .expectOne((r) => r.url === '/api/v1/competitions')
      .flush([{ id: 3, name: 'Liga Insular Cadete' }]);
    roster();
    await navigation;
    harness.detectChanges();
    await harness.fixture.whenStable();
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  const text = (element: Element | null) => element?.textContent?.replace(/\s+/g, ' ').trim();

  afterEach(() => http.verify());

  it('enseña la plantilla con apellidos, edad, tutores y teléfonos', async () => {
    const { page } = await render();

    expect(text(page.querySelector('h1'))).toBe('Cadete femenina');
    expect(text(page.querySelector('.subtitle'))).toBe('Temporada 2026-27 · Liga Insular Cadete');
    const players = page.querySelectorAll('#panel-roster .card-list')[0].querySelectorAll('li');
    expect(players.length).toBe(2);
    expect(text(players[0].querySelector('.player__name'))).toBe('Lucía Martín Díaz');
    expect(text(players[0].querySelector('.player__details'))).toMatch(/^\d+ años · Colocador$/);
    expect(text(players[0].querySelector('.contact'))).toBe(
      'Madre: Ana Martín Rojas · 612 345 678',
    );
    expect(players[0].querySelector('a')?.getAttribute('href')).toBe('tel:+34612345678');
    expect(text(players[1].querySelector('.contact'))).toBe('Teléfono · 622 118 904');
    expect(text(page.querySelector('.section-title'))).toBe('Entrenadores');
    expect(text(page.querySelectorAll('.card-list')[1].querySelector('.player__name'))).toBe(
      'Marta León Pérez',
    );
  });

  it('da el error del dorsal ocupado junto al campo y guarda uno libre', async () => {
    const { harness, page } = await render();

    (page.querySelector('.player .link-button') as HTMLButtonElement).click();
    await harness.fixture.whenStable();
    const shirt = page.querySelector('#shirt-301') as HTMLInputElement;
    expect(shirt.value).toBe('1');
    shirt.value = '7';
    shirt.dispatchEvent(new Event('input'));
    (page.querySelector('form.edit') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const taken = http.expectOne({ method: 'PATCH', url: '/api/v1/teams/41/roster/301' });
    expect(taken.request.body).toEqual({ shirtNumber: 7, position: 'colocador' });
    taken.flush(
      {
        detail: 'El dorsal 7 ya lo lleva Ainhoa P.',
        errors: [{ field: 'shirtNumber', message: 'El dorsal 7 ya lo lleva Ainhoa P.' }],
      },
      { status: 409, statusText: 'Conflict' },
    );
    await harness.fixture.whenStable();
    expect(text(page.querySelector('#shirt-error-301'))).toBe('El dorsal 7 ya lo lleva Ainhoa P.');
    expect(shirt.getAttribute('aria-invalid')).toBe('true');

    shirt.value = '4';
    shirt.dispatchEvent(new Event('input'));
    (page.querySelector('form.edit') as HTMLFormElement).dispatchEvent(new Event('submit'));
    http.expectOne({ method: 'PATCH', url: '/api/v1/teams/41/roster/301' }).flush({
      id: 301,
      person: { id: 11, displayName: 'Lucía M.', photoUrl: null },
      type: 'PLAYER',
      shirtNumber: 4,
      position: 'colocador',
    });
    await harness.fixture.whenStable();

    expect(page.querySelector('form.edit')).toBeNull();
    expect(text(page.querySelector('.player__shirt'))).toBe('Dorsal 4');
  });

  /** Abre «Partidos» y responde a las tres peticiones: próximos, sin resultado y resultados. */
  async function openMatches(
    harness: RouterTestingHarness,
    root: HTMLElement,
    data: { upcoming?: Match[]; pending?: Match[]; results?: Match[] },
  ) {
    root.querySelectorAll<HTMLButtonElement>('[role="tab"]')[1].click();
    await harness.fixture.whenStable();
    const requests = http.match((r) => r.url === '/api/v1/matches');
    expect(requests).toHaveLength(3);
    for (const request of requests) {
      expect(request.request.params.get('teamId')).toBe('41');
      const status = request.request.params.get('status');
      request.flush(
        page(
          status === 'SCHEDULED'
            ? (data.pending ?? [])
            : status === 'FINISHED'
              ? (data.results ?? [])
              : (data.upcoming ?? []),
        ),
      );
    }
    await harness.fixture.whenStable();
  }

  it('carga los próximos partidos del equipo al abrir «Partidos»', async () => {
    const { harness, page: root } = await render();

    const tabs = root.querySelectorAll<HTMLButtonElement>('[role="tab"]');
    expect(Array.from(tabs).map((t) => text(t))).toEqual([
      'Plantilla',
      'Partidos',
      'Entrenamientos',
      'Asistencia',
      'Avisos',
    ]);
    await openMatches(harness, root, {});

    expect(tabs[1].getAttribute('aria-selected')).toBe('true');
    expect(text(root.querySelector('#panel-matches .state'))).toBe(
      'No hay partidos programados por ahora.',
    );
    expect(root.querySelector('.pending')).toBeNull();
  });

  it('introduce el resultado set a set de un partido ya empezado (H38)', async () => {
    const { harness, page: root } = await render();
    const played = match(70, '2026-10-03T09:30:00Z');
    await openMatches(harness, root, {
      upcoming: [match(71, '2099-01-17T11:00:00Z')],
      pending: [played, match(72, '2099-01-10T11:00:00Z')],
    });

    // Solo el ya empezado espera su resultado
    expect(root.querySelectorAll('.pending')).toHaveLength(1);
    root.querySelector<HTMLButtonElement>('.pending__action')?.click();
    await harness.fixture.whenStable();

    const inputs = root.querySelectorAll<HTMLInputElement>('.sets__input');
    expect(inputs).toHaveLength(10);
    const points = [25, 20, 23, 25, 25, 18, 25, 22];
    points.forEach((value, i) => {
      inputs[i].value = String(value);
      inputs[i].dispatchEvent(new Event('input'));
    });
    await harness.fixture.whenStable();
    expect(text(root.querySelector('.sets__score'))).toContain('Resultado: 3-1');
    root.querySelector<HTMLFormElement>('.sets')?.dispatchEvent(new Event('submit'));

    const save = http.expectOne({ method: 'PUT', url: '/api/v1/matches/70/result' });
    expect(save.request.body).toEqual({
      sets: [
        { number: 1, homePoints: 25, awayPoints: 20 },
        { number: 2, homePoints: 23, awayPoints: 25 },
        { number: 3, homePoints: 25, awayPoints: 18 },
        { number: 4, homePoints: 25, awayPoints: 22 },
      ],
    });
    save.flush({
      ...played,
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: (save.request.body as { sets: Match['sets'] }).sets,
    });
    await harness.fixture.whenStable();

    expect(root.querySelector('.pending')).toBeNull();
    expect(text(root.querySelector('#panel-matches .fixture__sets'))).toContain(
      '25-20, 23-25, 25-18, 25-22',
    );
  });

  it('abre la convocatoria de un próximo partido con la plantilla del equipo (H44)', async () => {
    const { harness, page: root } = await render();
    await openMatches(harness, root, {
      upcoming: [match(71, '2099-01-17T11:00:00Z'), match(73, '2099-01-24T11:00:00Z')],
    });

    const buttons = root.querySelectorAll<HTMLButtonElement>('.upcoming__action');
    expect(buttons).toHaveLength(4);
    expect(text(buttons[0])).toContain('Convocatoria');
    expect(text(buttons[1])).toContain('Respuestas');
    buttons[0].click();
    await harness.fixture.whenStable();

    http.expectOne('/api/v1/matches/71/call-ups').flush({
      matchId: 71,
      team: null,
      respondBy: null,
      attending: 0,
      notAttending: 0,
      pending: 0,
      entries: [],
    });
    const roster = http.expectOne((r) => r.url === '/api/v1/matches/71/call-ups/candidates');
    expect(roster.request.params.get('teamId')).toBe('41');
    roster.flush([
      {
        person: { id: 9, displayName: 'Lucía M.', photoUrl: null },
        team: OWN,
        shirtNumber: 1,
        inRoster: true,
      },
    ]);
    await harness.fixture.whenStable();

    expect(text(root.querySelector('.upcoming__title'))).toBe('Convocatoria');
    expect(text(root.querySelector('.call-up legend'))).toContain('De la plantilla · 1 de 1');
    // Solo un formulario abierto: el otro partido sigue con sus dos botones
    expect(root.querySelectorAll('.upcoming__action')).toHaveLength(2);
  });

  it('publica al equipo o a una persona de él y enseña solo sus avisos (H34)', async () => {
    const { harness, page } = await render();

    page.querySelectorAll<HTMLButtonElement>('[role="tab"]')[4].click();
    await harness.fixture.whenStable();
    const mine = (id: number, teamId: number | null, recipientId: number | null) => ({
      id,
      audience: teamId ? 'TEAM' : 'PERSON',
      team: teamId ? { ...CADETE, id: teamId } : null,
      recipient: recipientId ? { id: recipientId, displayName: 'X.', photoUrl: null } : null,
      title: `Aviso ${id}`,
      body: '…',
      author: 'Marta L.',
      publishedAt: '2026-12-02T10:00:00Z',
      forPerson: null,
    });
    http
      .expectOne((r) => r.url === '/api/v1/announcements')
      .flush({
        content: [mine(1, 41, null), mine(2, 99, null), mine(3, null, 11), mine(4, null, 500)],
        page: 0,
        size: 100,
        totalElements: 4,
        totalPages: 1,
      });
    await harness.fixture.whenStable();

    const options = Array.from(page.querySelectorAll('#announcement-target option')).map((o) =>
      text(o),
    );
    expect(options).toEqual([
      'Elige a quién',
      'Cadete femenina (jugadores, tutores y entrenadores)',
      'Lucía Martín Díaz',
      'Ainhoa Pérez Rojas',
      'Marta León Pérez',
    ]);
    expect(Array.from(page.querySelectorAll('.item__title')).map((t) => text(t))).toEqual([
      'Aviso 1',
      'Aviso 3',
    ]);
  });

  it('enseña el horario semanal en «Entrenamientos» (H47)', async () => {
    const { harness, page } = await render();

    page.querySelectorAll<HTMLButtonElement>('[role="tab"]')[2].click();
    harness.detectChanges();
    await harness.fixture.whenStable();
    http.expectOne('/api/v1/teams/41/training-schedules').flush([]);
    http.expectOne('/api/v1/venues').flush([]);
    http.expectOne((r) => r.url === '/api/v1/teams/41/trainings').flush([]);
    harness.detectChanges();
    await harness.fixture.whenStable();

    expect(page.querySelector('#panel-trainings cv-weekly-schedule')).not.toBeNull();
    expect(page.textContent).toContain('Aún no hay horario');
  });

  it('dice que no está disponible un equipo que no entreno', async () => {
    const { page } = await render(() =>
      http
        .expectOne('/api/v1/teams/41/roster')
        .flush({ detail: 'Prohibido' }, { status: 403, statusText: 'Forbidden' }),
    );

    expect(text(page.querySelector('h1'))).toBe('Equipo no disponible');
    expect(page.querySelector('[role="tab"]')).toBeNull();
  });
});
