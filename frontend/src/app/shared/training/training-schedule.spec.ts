import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Venue } from '../../features/configuration/configuration.models';
import { clubToday } from '../club-time';
import { RECENT_DAYS, WeeklySchedule } from './training-schedule';
import { TrainingSchedule, TrainingSession } from './training.models';

const PUERTO: Venue = {
  id: 1,
  name: 'Pabellón del Puerto',
  address: 'Avenida Marítima, 12',
  latitude: null,
  longitude: null,
};
const MARINA: Venue = { ...PUERTO, id: 2, name: 'Polideportivo La Marina' };

const MONDAY: TrainingSchedule = {
  id: 11,
  teamId: 41,
  dayOfWeek: 1,
  startTime: '18:00',
  durationMinutes: 90,
  venue: PUERTO,
};
const WEDNESDAY: TrainingSchedule = { ...MONDAY, id: 12, dayOfWeek: 3, venue: MARINA };

function session(overrides: Partial<TrainingSession> & { id: number }): TrainingSession {
  return {
    teamId: 41,
    scheduleId: 11,
    // Lunes 11 de enero de 2027, 18:00 en Canarias (UTC+0 en invierno)
    startsAt: '2027-01-11T18:00:00Z',
    durationMinutes: 90,
    venue: PUERTO,
    cancelled: false,
    fromSchedule: true,
    attendanceTaken: false,
    ...overrides,
  };
}

describe('WeeklySchedule', () => {
  let http: HttpTestingController;

  async function render(
    slots: TrainingSchedule[] = [MONDAY, WEDNESDAY],
    trainings: TrainingSession[] = [
      session({ id: 1 }),
      session({ id: 2, startsAt: '2027-01-13T18:00:00Z', venue: MARINA, cancelled: true }),
      session({ id: 3, startsAt: '2027-01-15T17:00:00Z', scheduleId: null, fromSchedule: false }),
    ],
  ) {
    TestBed.configureTestingModule({
      imports: [WeeklySchedule],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(WeeklySchedule);
    fixture.componentRef.setInput('teamId', 41);
    await fixture.whenStable();
    flushLoad(slots, trainings);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function flushLoad(slots: TrainingSchedule[], trainings: TrainingSession[]) {
    http.expectOne('/api/v1/teams/41/training-schedules').flush(slots);
    http.expectOne('/api/v1/venues').flush([PUERTO, MARINA]);
    http.expectOne((r) => r.url === '/api/v1/teams/41/trainings').flush(trainings);
  }

  function texts(page: Element, selector: string): string[] {
    return Array.from(page.querySelectorAll(selector)).map((n) => n.textContent?.trim() ?? '');
  }

  afterEach(() => http.verify());

  it('enseña las franjas con su horario e instalación, y los próximos entrenamientos', async () => {
    const { page } = await render();

    const [schedule, upcoming] = Array.from(page.querySelectorAll('.schedule__list'));
    expect(texts(schedule, '.schedule__when')).toEqual([
      'Lunes · 18:00–19:30',
      'Miércoles · 18:00–19:30',
    ]);
    expect(texts(schedule, '.schedule__where')).toEqual([
      'Pabellón del Puerto',
      'Polideportivo La Marina',
    ]);
    expect(texts(upcoming, '.schedule__when')[0]).toBe('Lun 11 ene · 18:00–19:30');
    expect(texts(upcoming, '.schedule__badge')).toEqual(['Cancelado', 'Fuera del horario']);
  });

  it('añade un día y vuelve a cargar el horario', async () => {
    const { fixture, page } = await render([], []);
    expect(page.textContent).toContain('Aún no hay horario');

    const form = page.querySelector<HTMLFormElement>('form')!;
    const day = form.querySelector<HTMLSelectElement>('select')!;
    day.value = day.options[4].value;
    day.dispatchEvent(new Event('change'));
    const time = form.querySelector<HTMLInputElement>('input[type="time"]')!;
    time.value = '17:30';
    time.dispatchEvent(new Event('input'));
    form.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const post = http.expectOne('/api/v1/teams/41/training-schedules');
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({
      dayOfWeek: 5,
      startTime: '17:30',
      durationMinutes: 90,
      venueId: 1,
    });
    post.flush({ ...MONDAY, id: 13, dayOfWeek: 5, startTime: '17:30' });
    flushLoad([{ ...MONDAY, id: 13, dayOfWeek: 5, startTime: '17:30' }], []);
    await fixture.whenStable();
    expect(page.textContent).toContain('Viernes · 17:30–19:00');
  });

  it('cambia una franja con PUT', async () => {
    const { fixture, page } = await render();

    page.querySelector<HTMLButtonElement>('.schedule__actions .link-button')!.click();
    await fixture.whenStable();
    expect(page.querySelector('form h3')?.textContent).toContain('Cambiar el lunes');
    const day = page.querySelector<HTMLSelectElement>('form select')!;
    day.value = day.options[3].value;
    day.dispatchEvent(new Event('change'));
    page.querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const put = http.expectOne('/api/v1/training-schedules/11');
    expect(put.request.method).toBe('PUT');
    expect(put.request.body.dayOfWeek).toBe(4);
    put.flush({ ...MONDAY, dayOfWeek: 4 });
    flushLoad([{ ...MONDAY, dayOfWeek: 4 }, WEDNESDAY], []);
  });

  it('pide confirmar antes de quitar una franja', async () => {
    const { fixture, page } = await render();

    page.querySelector<HTMLButtonElement>('.link-button--danger')!.click();
    await fixture.whenStable();
    expect(page.querySelector('.schedule__confirm')?.textContent).toContain(
      'Se borran los próximos entrenamientos',
    );
    page.querySelector<HTMLButtonElement>('.schedule__confirm .button--danger')!.click();
    await fixture.whenStable();

    const del = http.expectOne('/api/v1/training-schedules/11');
    expect(del.request.method).toBe('DELETE');
    del.flush(null);
    flushLoad([WEDNESDAY], []);
  });

  it('avisa si el equipo no es suyo (403)', async () => {
    const { fixture, page } = await render([], []);

    page.querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    http
      .expectOne('/api/v1/teams/41/training-schedules')
      .flush({ detail: 'Prohibido' }, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();

    expect(page.querySelector('.alert')?.textContent).toContain(
      'No puedes cambiar el horario de este equipo',
    );
  });

  it('cancela un entrenamiento y lo reactiva (H48)', async () => {
    const { fixture, page } = await render();

    const upcoming = () => page.querySelectorAll('.schedule__list')[1];
    upcoming().querySelector<HTMLButtonElement>('.link-button--danger')!.click();
    await fixture.whenStable();
    const cancel = http.expectOne('/api/v1/trainings/1');
    expect(cancel.request.method).toBe('PATCH');
    expect(cancel.request.body).toEqual({ cancelled: true });
    cancel.flush(session({ id: 1, cancelled: true, scheduleId: null, fromSchedule: false }));
    await fixture.whenStable();
    expect(texts(upcoming(), '.schedule__badge')[0]).toBe('Cancelado');

    Array.from(upcoming().querySelectorAll<HTMLButtonElement>('.link-button'))
      .find((b) => b.textContent?.includes('Reactivar'))!
      .click();
    await fixture.whenStable();
    const reactivate = http.expectOne('/api/v1/trainings/1');
    expect(reactivate.request.body).toEqual({ cancelled: false });
    reactivate.flush(session({ id: 1, scheduleId: null, fromSchedule: false }));
  });

  it('mueve un entrenamiento a otra hora e instalación (H48)', async () => {
    const { fixture, page } = await render();

    Array.from(page.querySelectorAll<HTMLButtonElement>('.link-button'))
      .find((b) => b.textContent?.trim().startsWith('Mover'))!
      .click();
    await fixture.whenStable();
    const form = page.querySelector<HTMLFormElement>('.schedule__session-form')!;
    expect(form.querySelector('h4')?.textContent).toContain('Mover el Lun 11 ene');
    const when = form.querySelector<HTMLInputElement>('input[type="datetime-local"]')!;
    expect(when.value).toBe('2027-01-11T18:00');
    when.value = '2027-01-11T20:00';
    when.dispatchEvent(new Event('input'));
    const venue = form.querySelectorAll<HTMLSelectElement>('select')[1];
    venue.value = venue.options[1].value;
    venue.dispatchEvent(new Event('change'));
    form.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const move = http.expectOne('/api/v1/trainings/1');
    expect(move.request.method).toBe('PATCH');
    expect(move.request.body).toEqual({
      startsAt: '2027-01-11T20:00:00.000Z',
      durationMinutes: 90,
      venueId: 2,
    });
    move.flush(
      session({ id: 1, startsAt: '2027-01-11T20:00:00Z', venue: MARINA, fromSchedule: false }),
    );
    flushLoad([MONDAY, WEDNESDAY], []);
  });

  it('no deja mover un entrenamiento con la lista pasada, pero sí cancelarlo', async () => {
    const { page } = await render([MONDAY], [session({ id: 1, attendanceTaken: true })]);

    const actions = texts(page.querySelectorAll('.schedule__list')[1], '.link-button');
    expect(actions.some((text) => text.startsWith('Mover'))).toBe(false);
    expect(actions.some((text) => text.startsWith('Cancelar'))).toBe(true);
  });

  it('añade un entrenamiento suelto (H48)', async () => {
    const { fixture, page } = await render([MONDAY], []);

    Array.from(page.querySelectorAll<HTMLButtonElement>('button'))
      .find((b) => b.textContent?.includes('Añadir un entrenamiento suelto'))!
      .click();
    await fixture.whenStable();
    const form = page.querySelector<HTMLFormElement>('.schedule__session-form')!;
    const when = form.querySelector<HTMLInputElement>('input[type="datetime-local"]')!;
    when.value = '2027-01-15T17:00';
    when.dispatchEvent(new Event('input'));
    form.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const add = http.expectOne('/api/v1/teams/41/trainings');
    expect(add.request.method).toBe('POST');
    expect(add.request.body).toEqual({
      startsAt: '2027-01-15T17:00:00.000Z',
      durationMinutes: 90,
      venueId: 1,
    });
    add.flush(
      session({ id: 9, startsAt: '2027-01-15T17:00:00Z', scheduleId: null, fromSchedule: false }),
    );
    flushLoad(
      [MONDAY],
      [session({ id: 9, startsAt: '2027-01-15T17:00:00Z', scheduleId: null, fromSchedule: false })],
    );
    await fixture.whenStable();
    expect(page.textContent).toContain('Vie 15 ene · 17:00–18:30');
  });

  it('avisa del 409 al mover un entrenamiento que ya tiene la lista pasada', async () => {
    const { fixture, page } = await render();

    Array.from(page.querySelectorAll<HTMLButtonElement>('.link-button'))
      .find((b) => b.textContent?.trim().startsWith('Mover'))!
      .click();
    await fixture.whenStable();
    page
      .querySelector<HTMLFormElement>('.schedule__session-form')!
      .dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    http
      .expectOne('/api/v1/trainings/1')
      .flush({ detail: 'Conflicto' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(page.querySelector('.alert')?.textContent).toContain('no se puede mover, solo cancelar');
  });
});

describe('WeeklySchedule: pase de lista (H49)', () => {
  let http: HttpTestingController;
  const today = clubToday();
  const at = (day: string) => `${day}T12:00:00Z`;
  const shift = (days: number) => {
    const date = new Date(`${today}T12:00:00Z`);
    date.setUTCDate(date.getUTCDate() + days);
    return date.toISOString().slice(0, 10);
  };

  async function render(trainings: TrainingSession[]) {
    TestBed.configureTestingModule({
      imports: [WeeklySchedule],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(WeeklySchedule);
    fixture.componentRef.setInput('teamId', 41);
    fixture.componentRef.setInput('attendanceBase', '/mi-area/equipos/41/entrenamientos');
    await fixture.whenStable();
    http.expectOne('/api/v1/teams/41/training-schedules').flush([MONDAY]);
    http.expectOne('/api/v1/venues').flush([PUERTO]);
    const list = http.expectOne((r) => r.url === '/api/v1/teams/41/trainings');
    expect(list.request.params.get('from')).toBe(shift(-RECENT_DAYS));
    list.flush(trainings);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  afterEach(() => http.verify());

  it('ofrece pasar lista hoy, no en los próximos días, y corregir las de los últimos', async () => {
    const page = await render([
      session({ id: 1, startsAt: at(shift(-7)), attendanceTaken: true }),
      session({ id: 2, startsAt: at(shift(-3)) }),
      session({ id: 3, startsAt: at(shift(-2)), cancelled: true }),
      session({ id: 4, startsAt: at(today) }),
      session({ id: 5, startsAt: at(shift(2)) }),
    ]);

    const [upcoming, recent] = Array.from(
      page.querySelectorAll<HTMLElement>('section[aria-labelledby$="-title"] .schedule__list'),
    ).slice(-2);
    const upcomingLinks = Array.from(upcoming.querySelectorAll('a'));
    expect(upcomingLinks).toHaveLength(1);
    expect(upcomingLinks[0].textContent).toContain('Pasar lista');
    expect(upcomingLinks[0].getAttribute('href')).toBe('/mi-area/equipos/41/entrenamientos/4');

    // Del más reciente al más antiguo; el cancelado, sin lista
    const rows = Array.from(recent.querySelectorAll('li'));
    expect(rows.map((row) => row.querySelector('a')?.textContent?.trim() ?? '')).toEqual([
      '',
      expect.stringContaining('Pasar lista'),
      expect.stringContaining('Corregir lista'),
    ]);
    expect(rows[0].textContent).toContain('Cancelado');
    expect(rows[1].textContent).toContain('Sin lista');
    expect(rows[2].textContent).toContain('Lista pasada');
  });
});
