import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TeamSummary } from '../../teams/teams.models';
import { MyAttendance, MyCallUp, MyTraining } from '../me.api';
import { MyCallUps } from './my-call-ups';

const OWN: TeamSummary = {
  id: 5,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 6, name: 'Cadete', gender: 'FEMALE', sortOrder: 6 },
  seasonId: 2,
};
const ALISIOS: TeamSummary = { ...OWN, id: 6, name: 'CV Alisios', ownClub: false };

function callUp(id: number, overrides: Partial<MyCallUp> = {}): MyCallUp {
  return {
    id,
    match: {
      id: 100 + id,
      matchdayId: 1,
      matchdayNumber: 9,
      competitionId: 3,
      homeTeam: OWN,
      awayTeam: ALISIOS,
      venue: {
        id: 1,
        name: 'Polideportivo La Marina',
        address: '',
        latitude: null,
        longitude: null,
      },
      startsAt: '2027-01-17T11:00:00Z',
      status: 'SCHEDULED',
      homeSets: null,
      awaySets: null,
      sets: [],
      forfeitedTeamId: null,
    },
    team: OWN,
    person: { id: 9, displayName: 'Lucía M.', photoUrl: null },
    mine: false,
    response: 'PENDING',
    comment: null,
    respondBy: '2027-01-15T20:00:00Z',
    respondedAt: null,
    open: true,
    ...overrides,
  };
}

describe('MyCallUps', () => {
  let http: HttpTestingController;

  async function render(
    list: MyCallUp[],
    trainings: MyTraining[] = [],
    attendance: MyAttendance[] = [],
  ) {
    TestBed.configureTestingModule({
      imports: [MyCallUps],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(MyCallUps);
    const request = http.expectOne((r) => r.url === '/api/v1/me/call-ups');
    expect(request.request.params.get('status')).toBe('upcoming');
    request.flush(list);
    await fixture.whenStable();
    http.expectOne((r) => r.url === '/api/v1/me/trainings').flush(trainings);
    http.expectOne('/api/v1/me/attendance').flush(attendance);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function cards(page: HTMLElement): HTMLElement[] {
    return Array.from(page.querySelectorAll<HTMLElement>('.call-up-card'));
  }

  function button(card: HTMLElement, text: string): HTMLButtonElement {
    return Array.from(card.querySelectorAll('button')).find(
      (one) => one.textContent?.trim() === text,
    ) as HTMLButtonElement;
  }

  afterEach(() => http.verify());

  it('enseña cada convocatoria con su estado, de quién es y hasta cuándo', async () => {
    const { page } = await render([
      callUp(1),
      callUp(2, { mine: true, response: 'ATTENDING' }),
      callUp(3, { response: 'NOT_ATTENDING', open: false, comment: 'Tengo examen' }),
    ]);

    const [pending, answered, closed] = cards(page);
    expect(pending.querySelector('.badge')?.textContent).toContain('Pendiente');
    expect(pending.textContent).toContain('Lucía, tu menor');
    expect(pending.querySelector('h2')?.textContent).toContain('Cadete femenina vs CV Alisios');
    expect(pending.textContent).toContain('dom 17 ene, 11:00 · Polideportivo La Marina');
    expect(pending.textContent).toContain('Responde antes del vie 15 ene, 20:00');
    expect(button(pending, 'Asiste')).toBeDefined();
    expect(answered.querySelector('.badge')?.textContent).toContain('Asisto');
    expect(answered.textContent).toContain('Tú');
    expect(answered.textContent).toContain('Cambiar respuesta (hasta el vie 15 ene, 20:00)');
    expect(closed.classList).toContain('call-up-card--closed');
    expect(closed.querySelector('.badge')?.textContent).toContain('Plazo cerrado · No asiste');
    expect(closed.querySelector('button')).toBeNull();
  });

  it('responde «no asiste» con un comentario por un menor', async () => {
    const { fixture, page } = await render([callUp(1)]);
    const card = cards(page)[0];

    // Hasta elegir no hay nada que enviar
    expect(button(card, 'Enviar respuesta')).toBeUndefined();
    button(card, 'No asiste').click();
    await fixture.whenStable();
    expect(button(card, 'No asiste').getAttribute('aria-pressed')).toBe('true');
    const comment = card.querySelector<HTMLInputElement>('input[type=text]')!;
    comment.value = 'Tiene examen';
    comment.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(card.textContent).toContain('12 de 200 caracteres');
    button(card, 'Enviar respuesta').click();

    const request = http.expectOne({ method: 'PUT', url: '/api/v1/call-ups/1' });
    expect(request.request.body).toEqual({ response: 'NOT_ATTENDING', comment: 'Tiene examen' });
    request.flush(callUp(1, { response: 'NOT_ATTENDING', comment: 'Tiene examen' }));
    await fixture.whenStable();

    expect(page.querySelector('.notice')?.textContent).toContain(
      'Respuesta guardada: no asiste a Cadete femenina vs CV Alisios.',
    );
    expect(cards(page)[0].querySelector('.badge')?.textContent).toContain('No asiste');
    expect(cards(page)[0].textContent).toContain('«Tiene examen»');
  });

  it('cambia la respuesta empezando por la que había', async () => {
    const { fixture, page } = await render([
      callUp(2, { mine: true, response: 'NOT_ATTENDING', comment: 'Tengo examen' }),
    ]);
    const card = cards(page)[0];

    (card.querySelector('.link-button') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(button(card, 'No asisto').getAttribute('aria-pressed')).toBe('true');
    expect(card.querySelector<HTMLInputElement>('input[type=text]')?.value).toBe('Tengo examen');
    button(card, 'Asisto').click();
    card.querySelector<HTMLInputElement>('input[type=text]')!.value = '';
    card.querySelector<HTMLInputElement>('input[type=text]')!.dispatchEvent(new Event('input'));
    button(card, 'Enviar respuesta').click();

    const request = http.expectOne({ method: 'PUT', url: '/api/v1/call-ups/2' });
    expect(request.request.body).toEqual({ response: 'ATTENDING', comment: null });
    request.flush(callUp(2, { mine: true, response: 'ATTENDING' }));
  });

  it('cierra la tarjeta si el plazo terminó mientras tanto', async () => {
    const { fixture, page } = await render([callUp(1)]);
    const card = cards(page)[0];

    button(card, 'Asiste').click();
    await fixture.whenStable();
    button(card, 'Enviar respuesta').click();
    http
      .expectOne({ method: 'PUT', url: '/api/v1/call-ups/1' })
      .flush(
        { status: 409, detail: 'El plazo para responder terminó el vie 15 ene a las 20:00' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();

    const closed = cards(page)[0];
    expect(closed.classList).toContain('call-up-card--closed');
    expect(closed.querySelector('[role=alert]')?.textContent).toContain(
      'El plazo para responder terminó el vie 15 ene a las 20:00',
    );
    expect(button(closed, 'Asiste')).toBeUndefined();
  });

  it('avisa si no hay convocatorias', async () => {
    const { page } = await render([]);

    expect(page.textContent).toContain('No tienes convocatorias próximas.');
  });

  it('trae también las convocatorias pasadas con «Ver las pasadas» (H51)', async () => {
    const { fixture, page } = await render([callUp(1)]);

    const past = Array.from(page.querySelectorAll('button')).find(
      (one) => one.textContent?.trim() === 'Ver las pasadas',
    ) as HTMLButtonElement;
    past.click();
    const request = http.expectOne((r) => r.url === '/api/v1/me/call-ups');
    expect(request.request.params.get('status')).toBe('all');
    request.flush([callUp(1), callUp(3, { open: false, response: 'NOT_ATTENDING', mine: false })]);
    await fixture.whenStable();

    expect(cards(page)).toHaveLength(2);
    expect(cards(page)[1].textContent).toContain('Plazo cerrado · No asiste');
    expect(past.textContent?.trim()).toBe('Ver solo las próximas');
    expect(past.getAttribute('aria-pressed')).toBe('true');
  });

  it('enseña mis próximos entrenamientos y la asistencia mía y de mi menor (H51)', async () => {
    const SENIOR: TeamSummary = {
      ...OWN,
      id: 7,
      category: { id: 9, name: 'Sénior', gender: 'FEMALE', sortOrder: 9 },
    };
    const me = { id: 4, displayName: 'Rosa R.', photoUrl: null };
    const lucia = { id: 9, displayName: 'Lucía M.', photoUrl: null };
    const session = (id: number, startsAt: string, cancelled = false) => ({
      id,
      teamId: 5,
      scheduleId: 1,
      startsAt,
      durationMinutes: 90,
      venue: {
        id: 1,
        name: 'Pabellón del Puerto',
        address: '',
        latitude: null,
        longitude: null,
      },
      cancelled,
      fromSchedule: true,
      attendanceTaken: false,
    });
    const { page } = await render(
      [],
      [
        { session: session(1, '2027-01-12T18:00:00Z'), team: OWN, people: [lucia] },
        { session: session(2, '2027-01-13T20:00:00Z'), team: SENIOR, people: [me] },
        { session: session(3, '2027-01-14T18:00:00Z', true), team: OWN, people: [lucia] },
      ],
      [
        {
          person: me,
          mine: true,
          team: SENIOR,
          attendance: { counted: 18, attended: 13, rate: 13 / 18 },
        },
        {
          person: lucia,
          mine: false,
          team: OWN,
          attendance: { counted: 20, attended: 17, rate: 0.85 },
        },
      ],
    );

    const trainings = Array.from(page.querySelectorAll('.training'));
    expect(trainings[0].textContent).toContain('Mar 12 ene · 18:00–19:30');
    expect(trainings[0].textContent).toContain('Cadete femenina (Lucía) · Pabellón del Puerto');
    expect(trainings[1].textContent).toContain('Sénior femenina (tú)');
    expect(trainings[2].classList).toContain('training--cancelled');
    expect(trainings[2].textContent).toContain('Cancelado');

    const rows = Array.from(page.querySelectorAll('.attendance__row'));
    expect(rows[0].textContent).toContain('Tú · Sénior femenina');
    expect(rows[0].textContent).toContain('72 %');
    expect(rows[1].textContent).toContain('Lucía · Cadete femenina');
    expect(rows[1].textContent).toContain('17 de 20 entrenamientos con lista pasada');
    expect(page.textContent).toContain('Solo lo ves tú.');
  });
});
