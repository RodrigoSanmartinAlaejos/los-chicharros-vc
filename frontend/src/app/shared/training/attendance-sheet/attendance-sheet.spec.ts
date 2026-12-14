import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { clubToday } from '../../club-time';
import { AttendanceSheet as Sheet, TrainingSession } from '../training.models';
import { AttendanceSheet } from './attendance-sheet';

const TODAY = `${clubToday()}T00:30:00Z`;

function session(overrides: Partial<TrainingSession> = {}): TrainingSession {
  return {
    id: 7,
    teamId: 41,
    scheduleId: 11,
    startsAt: TODAY,
    durationMinutes: 90,
    venue: {
      id: 1,
      name: 'Pabellón del Puerto',
      address: 'Avenida Marítima, 12',
      latitude: null,
      longitude: null,
    },
    cancelled: false,
    fromSchedule: true,
    attendanceTaken: false,
    ...overrides,
  };
}

function sheet(overrides: Partial<TrainingSession> = {}, present: boolean | null = null): Sheet {
  const entry = (id: number, name: string, shirtNumber: number) => ({
    person: { id, displayName: name, photoUrl: null },
    shirtNumber,
    present,
    absenceReason: null,
  });
  return {
    session: session(overrides),
    entries: [entry(1, 'Lucía M.', 1), entry(2, 'Nerea A.', 3), entry(3, 'Irene P.', 4)],
  };
}

describe('AttendanceSheet', () => {
  let http: HttpTestingController;

  async function render(area: 'coach' | 'admin' = 'coach') {
    TestBed.configureTestingModule({
      imports: [AttendanceSheet],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({ id: '41', sessionId: '7' })),
            snapshot: { data: { area } },
          },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(AttendanceSheet);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  async function load(fixture: { whenStable(): Promise<unknown> }, data: Sheet) {
    http.expectOne('/api/v1/trainings/7/attendance').flush(data);
    http.expectOne('/api/v1/teams/41').flush({
      id: 41,
      name: 'Los Chicharros V.C.',
      ownClub: true,
      crestUrl: null,
      category: { id: 6, name: 'Cadete', gender: 'FEMALE' },
      seasonId: 1,
      players: [],
      coaches: [],
    });
    await fixture.whenStable();
  }

  function button(page: HTMLElement, text: string, index = 0): HTMLButtonElement {
    return Array.from(page.querySelectorAll<HTMLButtonElement>('button')).filter(
      (b) => b.textContent?.trim() === text,
    )[index];
  }

  afterEach(() => http.verify());

  it('marca a todas, cambia a una a «Ausente» con motivo y guarda la lista', async () => {
    const { fixture, page } = await render();
    await load(fixture, sheet());

    expect(page.querySelector('h1')?.textContent).toBe('Pasar lista');
    expect(page.textContent).toContain('0 de 3 asistieron');
    expect(page.querySelector('.breadcrumb')?.textContent).toContain('Cadete femenina');

    button(page, 'Todos asistieron').click();
    await fixture.whenStable();
    expect(page.textContent).toContain('3 de 3 asistieron');

    button(page, 'Ausente', 2).click();
    await fixture.whenStable();
    expect(button(page, 'Ausente', 2).getAttribute('aria-pressed')).toBe('true');
    expect(page.textContent).toContain('No escribas datos médicos.');
    const reason = page.querySelector<HTMLInputElement>('#reason-3')!;
    reason.value = ' Viaje familiar ';
    reason.dispatchEvent(new Event('input'));

    button(page, 'Guardar lista').click();
    const put = http.expectOne('/api/v1/trainings/7/attendance');
    expect(put.request.method).toBe('PUT');
    expect(put.request.body).toEqual([
      { personId: 1, present: true, absenceReason: null },
      { personId: 2, present: true, absenceReason: null },
      { personId: 3, present: false, absenceReason: 'Viaje familiar' },
    ]);
    const saved = sheet({ attendanceTaken: true }, true);
    saved.entries[2] = { ...saved.entries[2], present: false, absenceReason: 'Viaje familiar' };
    put.flush(saved);
    await fixture.whenStable();

    expect(page.querySelector('h1')?.textContent).toBe('Corregir lista');
    expect(page.querySelector('.notice')?.textContent).toContain('Lista guardada: 2 de 3');
  });

  it('pide marcar a todos antes de guardar', async () => {
    const { fixture, page } = await render();
    await load(fixture, sheet());

    button(page, 'Asistió').click();
    button(page, 'Guardar lista').click();
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Faltan por marcar 2');
  });

  it('no deja pasar lista en un entrenamiento de otro día ni cancelado', async () => {
    const future = await render();
    await load(future.fixture, sheet({ startsAt: '2099-01-12T18:00:00Z' }));
    expect(future.page.textContent).toContain('Aún no es el día');
    expect(button(future.page, 'Guardar lista')).toBeUndefined();
  });

  it('avisa si el entrenamiento no es de un equipo suyo (403)', async () => {
    const { fixture, page } = await render();
    http
      .expectOne('/api/v1/trainings/7/attendance')
      .flush(null, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();

    expect(page.querySelector('h1')?.textContent).toBe('Lista no disponible');
  });
});
