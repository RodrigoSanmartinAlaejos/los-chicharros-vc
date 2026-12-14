import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Match } from '../../features/matches/matches.models';
import { TeamSummary } from '../../features/teams/teams.models';
import { CallUpResponses } from './call-up-responses';
import { CallUpEntry, CallUpSheet } from './call-up.models';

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

function entry(overrides: Partial<CallUpEntry> & { id: number }): CallUpEntry {
  return {
    person: {
      id: overrides.id,
      firstName: 'Nombre',
      lastName: 'Apellido',
      birthDate: null,
      phone: null,
      imageConsent: false,
      photoUrl: null,
    },
    fromOtherTeam: false,
    originTeam: null,
    shirtNumber: null,
    response: 'PENDING',
    comment: null,
    respondedAt: null,
    guardians: [],
    ...overrides,
  };
}

const SHEET: CallUpSheet = {
  matchId: 20,
  team: OWN,
  respondBy: '2099-01-15T19:00:00Z',
  attending: 1,
  notAttending: 1,
  pending: 2,
  entries: [
    entry({
      id: 1,
      person: {
        id: 1,
        firstName: 'Lucía',
        lastName: 'Martín',
        birthDate: null,
        phone: null,
        imageConsent: true,
        photoUrl: null,
      },
      shirtNumber: 1,
      response: 'ATTENDING',
    }),
    entry({
      id: 2,
      person: {
        id: 2,
        firstName: 'Ainhoa',
        lastName: 'Pérez',
        birthDate: null,
        phone: null,
        imageConsent: false,
        photoUrl: null,
      },
      shirtNumber: 7,
      response: 'PENDING',
      guardians: [{ fullName: 'Luis Pérez', relationship: 'FATHER', phone: '622118904' }],
    }),
    entry({
      id: 3,
      person: {
        id: 3,
        firstName: 'Nerea',
        lastName: 'Afonso',
        birthDate: null,
        phone: null,
        imageConsent: false,
        photoUrl: null,
      },
      shirtNumber: 3,
      response: 'NOT_ATTENDING',
      comment: 'Tengo examen el lunes',
    }),
    entry({
      id: 4,
      person: {
        id: 4,
        firstName: 'Paula',
        lastName: 'Hernández',
        birthDate: null,
        phone: null,
        imageConsent: false,
        photoUrl: null,
      },
      fromOtherTeam: true,
      originTeam: INFANTIL,
      response: 'PENDING',
      guardians: [{ fullName: 'Rosa Díaz', relationship: 'MOTHER', phone: '634507221' }],
    }),
  ],
};

describe('CallUpResponses', () => {
  let http: HttpTestingController;

  async function render(sheet: CallUpSheet = SHEET) {
    TestBed.configureTestingModule({
      imports: [CallUpResponses],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(CallUpResponses);
    fixture.componentRef.setInput('match', MATCH);
    fixture.componentRef.setInput('teamId', OWN.id);
    await fixture.whenStable();
    http.expectOne('/api/v1/matches/20/call-ups').flush(sheet);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('cuenta las respuestas y ordena la plantilla por dorsal antes que los de otros equipos', async () => {
    const { page } = await render();

    const counts = Array.from(page.querySelectorAll('.responses__count')).map((li) =>
      li.textContent?.trim(),
    );
    expect(counts).toEqual(['Asisten 1', 'No asisten 1', 'Pendientes 2']);
    const names = Array.from(page.querySelectorAll('.responses__name')).map((n) =>
      n.textContent?.trim(),
    );
    expect(names).toEqual(['Lucía Martín', 'Nerea Afonso', 'Ainhoa Pérez', 'Paula Hernández']);
  });

  it('enseña el comentario y el estado de cada convocado', async () => {
    const { page } = await render();

    expect(page.querySelector('.responses__comment')?.textContent).toContain(
      'Tengo examen el lunes',
    );
    const badges = Array.from(page.querySelectorAll('.responses__badge')).map((b) =>
      b.textContent?.trim(),
    );
    expect(badges).toEqual(['Asiste', 'No asiste', 'Pendiente', 'Pendiente']);
  });

  it('da el teléfono del tutor a quien falta por responder, también si es de otro equipo', async () => {
    const { page } = await render();

    const phones = Array.from(page.querySelectorAll<HTMLAnchorElement>('.responses__contact a'));
    expect(phones.map((a) => a.getAttribute('href'))).toEqual(['tel:622118904', 'tel:634507221']);
    expect(page.querySelector('.responses__team')?.textContent).toContain('De Infantil femenina');
  });

  it('no enseña teléfonos a quien ya ha respondido', async () => {
    const { page } = await render({
      ...SHEET,
      entries: [SHEET.entries[0], SHEET.entries[2]],
    });

    expect(page.querySelector('.responses__contact')).toBeNull();
  });

  it('avisa de quien falta por responder y no tiene teléfono', async () => {
    const { page } = await render({
      ...SHEET,
      entries: [entry({ id: 5, shirtNumber: 9, response: 'PENDING' })],
    });

    expect(page.querySelector('.responses__no-phone')?.textContent).toContain(
      'Sin teléfono registrado',
    );
  });

  it('solo avisa de que caduca el teléfono si hay convocados de otros equipos', async () => {
    const withOthers = await render();
    expect(withOthers.page.querySelector('.responses__note')?.textContent).toContain(
      'los convocados de otros equipos',
    );
    TestBed.resetTestingModule();

    const ownOnly = await render({ ...SHEET, entries: SHEET.entries.slice(0, 3) });
    expect(ownOnly.page.querySelector('.responses__note')).toBeNull();
  });

  it('pide convocar cuando el partido no tiene convocatoria del equipo', async () => {
    const { fixture, page } = await render({ ...SHEET, team: null, entries: [], respondBy: null });
    const requested = vi.fn();
    fixture.componentInstance.changeRequested.subscribe(requested);

    expect(page.textContent).toContain('Aún no hay convocatoria');
    page.querySelector<HTMLButtonElement>('button')!.click();
    expect(requested).toHaveBeenCalled();
  });
});
