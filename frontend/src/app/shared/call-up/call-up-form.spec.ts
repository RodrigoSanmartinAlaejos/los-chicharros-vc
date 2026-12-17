import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Match } from '../../features/matches/matches.models';
import { TeamSummary } from '../../features/teams/teams.models';
import { CallUpForm } from './call-up-form';
import { CallUpCandidate, CallUpSheet } from './call-up.models';

const CADETE_F = { id: 6, name: 'Cadete', gender: 'FEMALE' as const, sortOrder: 6 };
const OWN: TeamSummary = {
  id: 5,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: CADETE_F,
  seasonId: 2,
};
const RIVAL: TeamSummary = { ...OWN, id: 6, name: 'CV Alisios', ownClub: false };
const INFANTIL: TeamSummary = {
  ...OWN,
  id: 7,
  category: { id: 4, name: 'Infantil', gender: 'FEMALE', sortOrder: 4 },
};
const MATCH: Match = {
  id: 20,
  matchdayId: 10,
  matchdayNumber: 9,
  competitionId: 3,
  homeTeam: OWN,
  awayTeam: RIVAL,
  venue: null,
  startsAt: '2099-01-17T11:00:00Z',
  status: 'SCHEDULED',
  homeSets: null,
  awaySets: null,
  sets: [],
  forfeitedTeamId: null,
};
const ROSTER: CallUpCandidate[] = [
  ['Lucía M.', 1],
  ['Nerea A.', 3],
  ['Sara M.', 11],
].map(([name, number], i) => ({
  person: { id: 100 + i, displayName: name as string, photoUrl: null },
  team: OWN,
  shirtNumber: number as number,
  inRoster: true,
}));
const EMPTY: CallUpSheet = {
  matchId: 20,
  team: null,
  respondBy: null,
  attending: 0,
  notAttending: 0,
  pending: 0,
  entries: [],
};

describe('CallUpForm', () => {
  let http: HttpTestingController;

  async function render(sheet: CallUpSheet = EMPTY) {
    TestBed.configureTestingModule({
      imports: [CallUpForm],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(CallUpForm);
    fixture.componentRef.setInput('match', MATCH);
    fixture.componentRef.setInput('teamId', OWN.id);
    await fixture.whenStable();
    http.expectOne('/api/v1/matches/20/call-ups').flush(sheet);
    http
      .expectOne(
        (request) =>
          request.url === '/api/v1/matches/20/call-ups/candidates' &&
          request.params.get('teamId') === '5' &&
          !request.params.has('search'),
      )
      .flush(ROSTER);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function checkboxes(page: HTMLElement) {
    return Array.from(page.querySelectorAll<HTMLInputElement>('input[type=checkbox]'));
  }

  function submit(page: HTMLElement) {
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
  }

  afterEach(() => http.verify());

  it('empieza con toda la plantilla marcada y la fecha dos días antes a las 20:00', async () => {
    const { page } = await render();

    expect(page.querySelector('legend')?.textContent).toContain('De la plantilla · 3 de 3');
    expect(checkboxes(page).every((box) => box.checked)).toBe(true);
    expect(page.querySelector<HTMLInputElement>('input[type=datetime-local]')?.value).toBe(
      '2099-01-15T20:00',
    );
    expect(page.querySelector('button[type=submit]')?.textContent).toContain(
      'Convocar a 3 jugadoras',
    );
  });

  it('convoca a los marcados con la fecha límite en UTC', async () => {
    const { fixture, page } = await render();
    let saved: CallUpSheet | undefined;
    fixture.componentInstance.saved.subscribe((sheet) => (saved = sheet));

    checkboxes(page)[2].click();
    await fixture.whenStable();
    expect(page.querySelector('legend')?.textContent).toContain('2 de 3');
    submit(page);

    const request = http.expectOne({ method: 'PUT', url: '/api/v1/matches/20/call-ups' });
    // 20:00 en Canarias en enero son las 20:00 UTC
    expect(request.request.body).toEqual({
      teamId: 5,
      respondBy: '2099-01-15T20:00:00.000Z',
      personIds: [100, 101],
    });
    request.flush({ ...EMPTY, team: OWN, pending: 2 });
    expect(saved?.pending).toBe(2);
  });

  it('busca en otros equipos del club y añade a una jugadora con su equipo', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    try {
      const { fixture, page } = await render();
      const search = page.querySelector<HTMLInputElement>('input[type=search]')!;
      search.value = 'paula';
      search.dispatchEvent(new Event('input'));
      vi.advanceTimersByTime(350);
      http
        .expectOne(
          (request) =>
            request.url === '/api/v1/matches/20/call-ups/candidates' &&
            request.params.get('search') === 'paula',
        )
        .flush([
          {
            person: { id: 200, displayName: 'Paula H.', photoUrl: null },
            team: INFANTIL,
            shirtNumber: 4,
            inRoster: false,
          },
        ]);
      await fixture.whenStable();

      const results = page.querySelector('.call-up__results') as HTMLElement;
      expect(results.textContent).toContain('Infantil femenina');
      (results.querySelector('button') as HTMLButtonElement).click();
      await fixture.whenStable();

      expect(page.textContent).toContain('Añadida');
      expect(page.querySelector('button[type=submit]')?.textContent).toContain(
        'Convocar a 4 jugadoras',
      );
      submit(page);
      const request = http.expectOne({ method: 'PUT', url: '/api/v1/matches/20/call-ups' });
      expect(request.request.body.personIds).toEqual([100, 101, 102, 200]);
      request.flush(EMPTY);
    } finally {
      vi.useRealTimers();
    }
  });

  it('vuelve a abrir la convocatoria guardada con sus convocados y su fecha', async () => {
    const sheet: CallUpSheet = {
      ...EMPTY,
      team: OWN,
      respondBy: '2099-01-14T19:00:00Z',
      pending: 2,
      entries: [100, 300].map((id) => ({
        id,
        person: {
          id,
          firstName: id === 300 ? 'Paula' : 'Lucía',
          lastName: id === 300 ? 'Hernández' : 'Martín',
          birthDate: null,
          phone: null,
          photoUrl: null,
          imageConsent: true,
        },
        fromOtherTeam: id === 300,
        originTeam: id === 300 ? INFANTIL : null,
        shirtNumber: 1,
        response: 'PENDING',
        comment: null,
        respondedAt: null,
        guardians: [],
      })),
    };
    const { page } = await render(sheet);

    expect(page.querySelector('legend')?.textContent).toContain('1 de 3');
    expect(page.querySelector<HTMLInputElement>('input[type=datetime-local]')?.value).toBe(
      '2099-01-14T19:00',
    );
    expect(page.textContent).toContain('Paula Hernández');
    expect(page.querySelector('button[type=submit]')?.textContent).toContain(
      'Guardar convocatoria (2)',
    );
  });

  it('no envía una fecha límite posterior al partido y enseña los errores de la API', async () => {
    const { fixture, page } = await render();
    const date = page.querySelector<HTMLInputElement>('input[type=datetime-local]')!;
    date.value = '2099-01-18T20:00';
    date.dispatchEvent(new Event('input'));
    submit(page);
    await fixture.whenStable();
    expect(page.querySelector('.field__error')?.textContent).toContain('anterior al partido');
    http.expectNone({ method: 'PUT' });

    date.value = '2099-01-15T20:00';
    date.dispatchEvent(new Event('input'));
    submit(page);
    http.expectOne({ method: 'PUT' }).flush(
      {
        status: 400,
        errors: [{ field: 'personIds[1]', message: 'No es jugador de ningún equipo del club' }],
      },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();
    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'Nerea A.: No es jugador de ningún equipo del club',
    );
  });
});
