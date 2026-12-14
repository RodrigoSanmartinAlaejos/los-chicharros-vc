import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Venue } from '../../features/configuration/configuration.models';
import { WeeklySchedule } from './training-schedule';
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
});
