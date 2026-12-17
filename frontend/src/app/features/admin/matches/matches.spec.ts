import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { Role } from '../../../core/auth/roles';
import { Competition } from '../../competitions/competitions.models';
import { Category, Season, Venue } from '../../configuration/configuration.models';
import { TeamSummary } from '../../teams/teams.models';
import { Matches } from './matches';
import { Match, MatchdaySchedule } from '../../matches/matches.models';

const SEASONS: Season[] = [
  { id: 2, name: '2026-27', startDate: '2026-09-01', endDate: '2027-06-30', active: true },
];
const VENUES: Venue[] = [
  {
    id: 1,
    name: 'Pabellón del Puerto',
    address: 'Avenida Marítima, 12',
    latitude: null,
    longitude: null,
  },
];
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
const RIVAL: TeamSummary = { ...OWN, id: 6, name: 'Roque Vóley', ownClub: false };
const MATCH: Match = {
  id: 20,
  matchdayId: 10,
  matchdayNumber: 1,
  competitionId: 3,
  homeTeam: OWN,
  awayTeam: RIVAL,
  venue: VENUES[0],
  startsAt: '2026-10-03T09:30:00Z',
  status: 'SCHEDULED',
  homeSets: null,
  awaySets: null,
  sets: [],
  forfeitedTeamId: null,
};
const J1: MatchdaySchedule = {
  id: 10,
  competitionId: 3,
  number: 1,
  scheduledDate: '2026-10-03',
  matches: [MATCH],
};
const J2: MatchdaySchedule = { ...J1, id: 11, number: 2, scheduledDate: '2026-10-17', matches: [] };

describe('Matches', () => {
  let http: HttpTestingController;

  async function render(schedule: MatchdaySchedule[], roles: Role[] = ['COORDINATOR']) {
    TestBed.configureTestingModule({
      imports: [Matches],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: { roles: signal(roles) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Matches);
    await fixture.whenStable();
    http.expectOne('/api/v1/seasons').flush(SEASONS);
    http.expectOne('/api/v1/venues').flush(VENUES);
    http.expectOne((request) => request.url === '/api/v1/competitions').flush([LIGA]);
    await fixture.whenStable();
    flushSchedule(schedule);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function flushSchedule(schedule: MatchdaySchedule[]) {
    http.expectOne('/api/v1/competitions/3/matchdays').flush(schedule);
    http
      .expectOne(
        (request) =>
          request.url === '/api/v1/teams' &&
          request.params.get('seasonId') === '2' &&
          request.params.get('categoryId') === '6',
      )
      .flush([OWN, RIVAL]);
  }

  function pick(element: HTMLSelectElement, index: number) {
    element.value = element.options[index].value;
    element.dispatchEvent(new Event('change'));
  }

  function select(page: HTMLElement, selector: string, index: number) {
    const element = page.querySelector(selector) as HTMLSelectElement;
    element.value = element.options[index].value;
    element.dispatchEvent(new Event('change'));
  }

  afterEach(() => http.verify());

  it('muestra cada jornada con sus partidos en la hora de Canarias', async () => {
    const { page } = await render([J1, J2]);

    const headings = Array.from(page.querySelectorAll('.matchday h2')).map((h) => h.textContent);
    expect(headings).toEqual(['Jornada 1 · 03/10/2026', 'Jornada 2 · 17/10/2026']);
    const row = page.querySelector('tbody tr') as HTMLElement;
    // 09:30 UTC son las 10:30 en Canarias en octubre
    expect(row.textContent).toContain('10:30');
    expect(row.textContent).toContain('Los Chicharros V.C.');
    expect(row.textContent).toContain('Pabellón del Puerto');
    expect(row.querySelector('.badge')?.textContent).toContain('Programado');
    expect(page.textContent).toContain('Todavía no hay partidos en esta jornada');
  });

  it('crea un partido en una jornada con la hora de Canarias', async () => {
    const { fixture, page } = await render([J1, J2]);

    (page.querySelectorAll('.matchday .panel__header .button')[1] as HTMLButtonElement).click();
    await fixture.whenStable();
    expect((page.querySelector('#match-starts-at') as HTMLInputElement).value).toBe(
      '2026-10-17T10:00',
    );
    select(page, '#match-home', 2);
    select(page, '#match-away', 1);
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const create = http.expectOne({ method: 'POST', url: '/api/v1/matches' });
    expect(create.request.body).toEqual({
      matchdayId: 11,
      homeTeamId: 6,
      awayTeamId: 5,
      startsAt: '2026-10-17T09:00:00.000Z',
      venueId: null,
    });
    create.flush({ ...MATCH, id: 21, matchdayId: 11, homeTeam: RIVAL, awayTeam: OWN });
    flushSchedule([J1, J2]);
    await fixture.whenStable();

    expect(page.querySelector('form')).toBeNull();
  });

  it('no deja poner el mismo equipo de local y de visitante', async () => {
    const { fixture, page } = await render([J1]);

    (page.querySelector('.matchday .panel__header .button') as HTMLButtonElement).click();
    await fixture.whenStable();
    select(page, '#match-home', 1);
    select(page, '#match-away', 1);
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(page.querySelector('#match-away-error')?.textContent).toContain('distinto del local');
  });

  it('aplaza un partido y deja volver a programarlo', async () => {
    const { fixture, page } = await render([J1]);

    const aplazar = Array.from(page.querySelectorAll('tbody .link-button')).find((button) =>
      button.textContent?.trim().startsWith('Aplazar'),
    ) as HTMLButtonElement;
    aplazar.click();
    const postpone = http.expectOne({ method: 'PATCH', url: '/api/v1/matches/20' });
    expect(postpone.request.body).toEqual({ status: 'POSTPONED' });
    postpone.flush({ ...MATCH, status: 'POSTPONED' });
    flushSchedule([{ ...J1, matches: [{ ...MATCH, status: 'POSTPONED' }] }]);
    await fixture.whenStable();

    expect(page.querySelector('tbody .badge')?.textContent).toContain('Aplazado');
    const reprogramar = Array.from(page.querySelectorAll('tbody .link-button')).find((button) =>
      button.textContent?.trim().startsWith('Reprogramar'),
    ) as HTMLButtonElement;
    reprogramar.click();
    await fixture.whenStable();
    const date = page.querySelector('#reschedule-20') as HTMLInputElement;
    date.value = '2026-10-21T19:00';
    date.dispatchEvent(new Event('input'));
    (page.querySelector('.inline-form') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const reschedule = http.expectOne({ method: 'PATCH', url: '/api/v1/matches/20' });
    expect(reschedule.request.body).toEqual({
      status: 'SCHEDULED',
      startsAt: '2026-10-21T18:00:00.000Z',
    });
    reschedule.flush(MATCH);
    flushSchedule([J1]);
    await fixture.whenStable();
  });

  it('cancela un partido tras confirmarlo', async () => {
    const { fixture, page } = await render([J1]);

    const cancelar = Array.from(page.querySelectorAll('tbody .link-button')).find((button) =>
      button.textContent?.trim().startsWith('Cancelar'),
    ) as HTMLButtonElement;
    cancelar.click();
    await fixture.whenStable();
    (page.querySelector('.confirm .button--danger') as HTMLButtonElement).click();

    const cancel = http.expectOne({ method: 'PATCH', url: '/api/v1/matches/20' });
    expect(cancel.request.body).toEqual({ status: 'CANCELLED' });
    cancel.flush({ ...MATCH, status: 'CANCELLED' });
    flushSchedule([{ ...J1, matches: [{ ...MATCH, status: 'CANCELLED' }] }]);
    await fixture.whenStable();

    expect(page.querySelector('tbody .badge')?.classList).toContain('status--cancelled');
  });

  function button(page: HTMLElement, text: string): HTMLButtonElement {
    return Array.from(page.querySelectorAll('tbody .link-button')).find((one) =>
      one.textContent?.trim().startsWith(text),
    ) as HTMLButtonElement;
  }

  /** Escribe los puntos de los sets en el formulario de sets, por orden. */
  function fillSets(page: HTMLElement, points: number[]): void {
    const inputs = page.querySelectorAll<HTMLInputElement>('.sets__input');
    points.forEach((value, i) => {
      inputs[i].value = String(value);
      inputs[i].dispatchEvent(new Event('input'));
    });
  }

  it('pone el resultado set a set de un partido jugado (H38)', async () => {
    const { fixture, page } = await render([J1]);

    button(page, 'Resultado').click();
    await fixture.whenStable();
    fillSets(page, [25, 20, 23, 25, 25, 18, 25, 22]);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const save = http.expectOne({ method: 'PUT', url: '/api/v1/matches/20/result' });
    expect(save.request.body.sets).toHaveLength(4);
    const finished: Match = {
      ...MATCH,
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: save.request.body.sets,
    };
    save.flush(finished);
    flushSchedule([{ ...J1, matches: [finished] }]);
    await fixture.whenStable();

    expect(page.querySelector('tbody .badge')?.textContent).toContain('Finalizado');
    expect(page.querySelector('tbody .badge')?.textContent).toContain('3-1');
    expect(page.querySelector('.sets-detail')?.textContent?.replace(/\s+/g, ' ')).toContain(
      '25-20, 23-25, 25-18, 25-22',
    );
    // Ya tiene resultado: ahora se corrige (H40)
    expect(button(page, 'Resultado')).toBeUndefined();
    expect(button(page, 'Corregir')).toBeDefined();
  });

  it('corrige un resultado finalizado empezando por los sets que tiene (H40)', async () => {
    const finished: Match = {
      ...MATCH,
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: [
        { number: 1, homePoints: 25, awayPoints: 19 },
        { number: 2, homePoints: 22, awayPoints: 25 },
        { number: 3, homePoints: 25, awayPoints: 21 },
        { number: 4, homePoints: 25, awayPoints: 23 },
      ],
    };
    const { fixture, page } = await render([{ ...J1, matches: [finished] }]);

    button(page, 'Corregir').click();
    await fixture.whenStable();
    const card = page.querySelector('.result-card') as HTMLElement;
    expect(card.querySelector('h3')?.textContent).toContain('Corregir resultado');
    expect(card.textContent).toContain('ahora 3-1');
    expect(card.textContent?.replace(/\s+/g, ' ')).toContain('queda en el historial del partido');
    // La coordinación no tiene el historial: el texto va sin enlace
    expect(card.querySelector('a')).toBeNull();
    const inputs = page.querySelectorAll<HTMLInputElement>('.sets__input');
    expect(Array.from(inputs).map((input) => input.value)).toEqual([
      '25',
      '19',
      '22',
      '25',
      '25',
      '21',
      '25',
      '23',
      '',
      '',
    ]);
    expect(card.querySelector('button[type=submit]')?.textContent).toContain('Guardar corrección');

    // Cambia el cuarto set y añade el quinto: 3-2
    fillSets(page, [25, 19, 22, 25, 20, 25, 25, 23, 15, 12]);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));
    const save = http.expectOne({ method: 'PUT', url: '/api/v1/matches/20/result' });
    expect(save.request.body.sets).toHaveLength(5);
    const corrected: Match = { ...finished, awaySets: 2, sets: save.request.body.sets };
    save.flush(corrected);
    flushSchedule([{ ...J1, matches: [corrected] }]);
    await fixture.whenStable();

    expect(page.textContent).toContain(
      'Resultado corregido: Los Chicharros V.C. - Roque Vóley, 3-2.',
    );
  });

  it('enlaza el historial del partido al administrador al corregir', async () => {
    const finished: Match = { ...MATCH, status: 'FINISHED', homeSets: 3, awaySets: 0, sets: [] };
    const { fixture, page } = await render([{ ...J1, matches: [finished] }], ['ADMIN']);

    button(page, 'Corregir').click();
    await fixture.whenStable();

    const link = page.querySelector<HTMLAnchorElement>('.result-card__note a');
    expect(link?.textContent).toContain('historial del partido');
    expect(link?.getAttribute('href')).toBe('/gestion/configuracion/historial?entityId=20');
  });

  it('corrige una incomparecencia con el formulario vacío (H40)', async () => {
    const forfeited: Match = {
      ...MATCH,
      status: 'FORFEITED',
      homeSets: 3,
      awaySets: 0,
      forfeitedTeamId: RIVAL.id,
      sets: [1, 2, 3].map((number) => ({ number, homePoints: 25, awayPoints: 0 })),
    };
    const { fixture, page } = await render([{ ...J1, matches: [forfeited] }]);

    button(page, 'Corregir').click();
    await fixture.whenStable();

    expect(page.querySelector('.result-card')?.textContent).toContain(
      'ahora incomparecencia de Roque Vóley',
    );
    const inputs = page.querySelectorAll<HTMLInputElement>('.sets__input');
    expect(Array.from(inputs).every((input) => input.value === '')).toBe(true);
  });

  it('entre dos rivales corrige empezando por el marcador que tiene', async () => {
    const rivals: Match = {
      ...MATCH,
      homeTeam: RIVAL,
      awayTeam: { ...RIVAL, id: 7, name: 'Anaga Vóley' },
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: [],
    };
    const { fixture, page } = await render([{ ...J1, matches: [rivals] }]);

    button(page, 'Corregir').click();
    await fixture.whenStable();

    const selects = page.querySelectorAll<HTMLSelectElement>('.score__select');
    expect(selects[0].selectedOptions[0].textContent?.trim()).toBe('3');
    expect(selects[1].selectedOptions[0].textContent?.trim()).toBe('1');
    expect(page.querySelector('.sets__input')).toBeNull();
  });

  it('marca el set imposible sin enviar nada y enseña los errores de la API en su set', async () => {
    const { fixture, page } = await render([J1]);

    button(page, 'Resultado').click();
    await fixture.whenStable();
    fillSets(page, [25, 20, 23, 25, 25, 24]);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const errors = page.querySelectorAll('.sets__error');
    expect(errors).toHaveLength(1);
    expect(errors[0].textContent).toContain('Un set se gana con 2 puntos de ventaja.');
    http.expectNone({ method: 'PUT' });

    // La API manda: su error en sets[3] va junto al cuarto set
    fillSets(page, [25, 20, 23, 25, 25, 18, 26, 20]);
    await fixture.whenStable();
    expect(page.querySelectorAll('.sets__error')).toHaveLength(1);
    fillSets(page, [25, 20, 23, 25, 25, 18, 25, 20]);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));
    http
      .expectOne({ method: 'PUT', url: '/api/v1/matches/20/result' })
      .flush(
        { status: 400, errors: [{ field: 'sets[3]', message: 'Error de la API' }] },
        { status: 400, statusText: 'Bad Request' },
      );
    await fixture.whenStable();
    expect(page.querySelectorAll('.sets__row')[3].textContent).toContain('Error de la API');
  });

  const OTHER_RIVAL: TeamSummary = { ...RIVAL, id: 7, name: 'Anaga Vóley' };
  const BETWEEN_RIVALS: Match = { ...MATCH, id: 21, homeTeam: RIVAL, awayTeam: OTHER_RIVAL };

  it('entre dos rivales guarda solo el marcador (H42)', async () => {
    const { fixture, page } = await render([{ ...J1, matches: [BETWEEN_RIVALS] }]);

    button(page, 'Resultado').click();
    await fixture.whenStable();
    expect(page.querySelectorAll('.sets__input')).toHaveLength(0);
    // Sin elegir nada, o un marcador imposible, no se envía
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(page.querySelector('.score .sets__error')?.textContent).toContain(
      'Elige los sets que ha ganado cada equipo.',
    );
    const [home, away] = Array.from(page.querySelectorAll<HTMLSelectElement>('.score__select'));
    // Opciones: «—», 0, 1, 2, 3
    pick(home, 4);
    pick(away, 4);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(page.querySelector('.score .sets__error')?.textContent).toContain(
      'Uno de los dos tiene que llegar a 3 sets',
    );
    http.expectNone({ method: 'PUT' });

    pick(away, 2);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const save = http.expectOne({ method: 'PUT', url: '/api/v1/matches/21/result' });
    expect(save.request.body).toEqual({ homeSets: 3, awaySets: 1 });
    const finished: Match = { ...BETWEEN_RIVALS, status: 'FINISHED', homeSets: 3, awaySets: 1 };
    save.flush(finished);
    flushSchedule([{ ...J1, matches: [finished] }]);
    await fixture.whenStable();

    expect(page.querySelector('tbody .badge')?.textContent).toContain('3-1');
    expect(page.querySelector('.sets-detail')).toBeNull();
  });

  it('entre dos rivales deja añadir los puntos de cada set', async () => {
    const { fixture, page } = await render([{ ...J1, matches: [BETWEEN_RIVALS] }]);

    button(page, 'Resultado').click();
    await fixture.whenStable();
    const toggle = page.querySelector('.sets__toggle') as HTMLButtonElement;
    expect(toggle.textContent).toContain('Añadir los puntos de cada set');
    toggle.click();
    await fixture.whenStable();
    expect(page.querySelector('.score__select')).toBeNull();
    fillSets(page, [25, 20, 23, 25, 25, 18, 25, 22]);
    (page.querySelector('.sets') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const save = http.expectOne({ method: 'PUT', url: '/api/v1/matches/21/result' });
    expect(save.request.body.sets).toHaveLength(4);
    expect(save.request.body.homeSets).toBeUndefined();
    save.flush({ ...BETWEEN_RIVALS, status: 'FINISHED', homeSets: 3, awaySets: 1 });
    flushSchedule([{ ...J1, matches: [BETWEEN_RIVALS] }]);
    await fixture.whenStable();
  });

  it('con un equipo del club no ofrece guardar solo el marcador', async () => {
    const { fixture, page } = await render([J1]);

    button(page, 'Resultado').click();
    await fixture.whenStable();
    expect(page.querySelector('.score__select')).toBeNull();
    expect(page.querySelector('.sets__toggle')).toBeNull();
    expect(page.querySelectorAll('.sets__input')).toHaveLength(10);
  });

  function forfeitForm(page: HTMLElement): HTMLFormElement {
    return page.querySelector('form.forfeit') as HTMLFormElement;
  }

  it('registra una incomparecencia con la sanción de la competición (H41)', async () => {
    const { fixture, page } = await render([J1]);

    button(page, 'Incomparecencia').click();
    await fixture.whenStable();
    expect(forfeitForm(page).textContent).toContain('se le resta 1 punto de sanción');
    // Sin elegir equipo no se envía
    forfeitForm(page).dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(forfeitForm(page).textContent).toContain('Elige el equipo que no se presentó.');
    http.expectNone({ method: 'POST' });

    const radios = forfeitForm(page).querySelectorAll<HTMLInputElement>('input[type=radio]');
    expect(radios).toHaveLength(2);
    radios[1].click();
    forfeitForm(page).dispatchEvent(new Event('submit'));

    const save = http.expectOne({ method: 'POST', url: '/api/v1/matches/20/forfeit' });
    expect(save.request.body).toEqual({ forfeitedTeamId: RIVAL.id });
    const forfeited: Match = {
      ...MATCH,
      status: 'FORFEITED',
      homeSets: 3,
      awaySets: 0,
      forfeitedTeamId: RIVAL.id,
      sets: [1, 2, 3].map((number) => ({ number, homePoints: 25, awayPoints: 0 })),
    };
    save.flush(forfeited);
    flushSchedule([{ ...J1, matches: [forfeited] }]);
    await fixture.whenStable();

    expect(page.textContent).toContain('Incomparecencia registrada: Roque Vóley no se presentó');
    expect(page.querySelector('tbody .badge')?.textContent).toContain('Incomparecencia');
    expect(page.querySelector('tbody .badge')?.textContent).toContain('3-0');
    expect(page.querySelector('.sets-detail')?.textContent).toContain(
      'No se presentó: Roque Vóley',
    );
  });

  it('pide confirmar antes de sustituir un resultado por una incomparecencia', async () => {
    const finished: Match = {
      ...MATCH,
      status: 'FINISHED',
      homeSets: 3,
      awaySets: 1,
      sets: [],
    };
    const { fixture, page } = await render([{ ...J1, matches: [finished] }]);

    button(page, 'Incomparecencia').click();
    await fixture.whenStable();
    forfeitForm(page).querySelectorAll<HTMLInputElement>('input[type=radio]')[0].click();
    forfeitForm(page).dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(forfeitForm(page).textContent).toContain('Se sustituye el resultado 3-1');
    http.expectNone({ method: 'POST' });
    forfeitForm(page).dispatchEvent(new Event('submit'));
    http
      .expectOne({ method: 'POST', url: '/api/v1/matches/20/forfeit' })
      .flush(
        { status: 409, detail: 'Un partido aplazado o cancelado no tiene resultado' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();
    expect(forfeitForm(page).textContent).toContain('Un partido aplazado o cancelado');
  });

  it('no ofrece incomparecencia a un partido que no se ha jugado', async () => {
    const future: Match = { ...MATCH, id: 22, startsAt: '2099-05-15T10:00:00Z' };
    const { page } = await render([{ ...J1, matches: [future] }]);

    expect(button(page, 'Incomparecencia')).toBeUndefined();
  });

  it('enseña «Ver historial» de cada partido solo al administrador (H43)', async () => {
    const { page } = await render([J1], ['ADMIN']);

    const link = page.querySelector<HTMLAnchorElement>('tbody a.link-button');
    expect(link?.textContent).toContain('Ver historial');
    expect(link?.getAttribute('href')).toBe('/gestion/configuracion/historial?entityId=20');
  });

  it('no enseña «Ver historial» a la coordinación', async () => {
    const { page } = await render([J1]);

    expect(page.querySelector('tbody a.link-button')).toBeNull();
  });

  it('no ofrece poner resultado a un partido que no se ha jugado', async () => {
    const future: Match = { ...MATCH, startsAt: '2099-05-15T10:00:00Z' };
    const { page } = await render([{ ...J1, matches: [future] }]);

    expect(button(page, 'Resultado')).toBeUndefined();
  });

  it('ofrece la convocatoria solo en los próximos partidos de un equipo del club (H44)', async () => {
    const future: Match = { ...MATCH, id: 22, startsAt: '2099-05-15T10:00:00Z' };
    const rivals: Match = {
      ...future,
      id: 23,
      homeTeam: RIVAL,
      awayTeam: { ...RIVAL, id: 7, name: 'Anaga Vóley' },
    };
    const { fixture, page } = await render([{ ...J1, matches: [MATCH, future, rivals] }]);

    const buttons = Array.from(page.querySelectorAll('tbody .link-button')).filter((one) =>
      one.textContent?.trim().startsWith('Convocatoria'),
    ) as HTMLButtonElement[];
    // El partido ya jugado y el de dos rivales no se convocan
    expect(buttons).toHaveLength(1);
    buttons[0].click();
    await fixture.whenStable();

    http.expectOne('/api/v1/matches/22/call-ups').flush({
      matchId: 22,
      team: null,
      respondBy: null,
      attending: 0,
      notAttending: 0,
      pending: 0,
      entries: [],
    });
    http
      .expectOne(
        (r) => r.url === '/api/v1/matches/22/call-ups/candidates' && r.params.get('teamId') === '5',
      )
      .flush([]);
    await fixture.whenStable();
    expect(page.querySelector('.call-up-card h3')?.textContent).toContain('Convocatoria');
    expect(page.querySelector('.call-up-card')?.textContent).toContain(
      'La plantilla no tiene jugadores',
    );
  });

  it('abre las respuestas de la convocatoria de un próximo partido (H46)', async () => {
    const future: Match = { ...MATCH, id: 22, startsAt: '2099-05-15T10:00:00Z' };
    const { fixture, page } = await render([{ ...J1, matches: [future] }]);

    const respuestas = Array.from(page.querySelectorAll('tbody .link-button')).find((one) =>
      one.textContent?.trim().startsWith('Respuestas'),
    ) as HTMLButtonElement;
    respuestas.click();
    await fixture.whenStable();

    http.expectOne('/api/v1/matches/22/call-ups').flush({
      matchId: 22,
      team: future.homeTeam,
      respondBy: null,
      attending: 1,
      notAttending: 0,
      pending: 0,
      entries: [
        {
          id: 31,
          person: {
            id: 1,
            firstName: 'Lucía',
            lastName: 'Martín',
            birthDate: null,
            phone: null,
            imageConsent: false,
            photoUrl: null,
          },
          fromOtherTeam: false,
          originTeam: null,
          shirtNumber: 7,
          response: 'ATTENDING',
          comment: 'Llego justa',
          respondedAt: '2099-05-10T10:00:00Z',
          guardians: [],
        },
      ],
    });
    await fixture.whenStable();
    const card = page.querySelector('.call-up-card');
    expect(card?.querySelector('h3')?.textContent).toContain('Respuestas');
    expect(card?.textContent).toContain('Asisten 1');
    expect(card?.textContent).toContain('Llego justa');
  });

  it('avisa si la competición no tiene jornadas', async () => {
    const { page } = await render([]);

    expect(page.textContent).toContain('todavía no tiene jornadas');
  });
});
