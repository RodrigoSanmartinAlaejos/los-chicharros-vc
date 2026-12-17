import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { PlayerStats, TeamStats } from '../training.models';
import { TeamAttendance, isLow, percent } from './team-attendance';

function player(
  id: number,
  name: string,
  shirtNumber: number,
  counted: number,
  attended: number,
  callUps = 7,
  accepted = 7,
): PlayerStats {
  return {
    person: { id, displayName: name, photoUrl: null },
    shirtNumber,
    attendance: { counted, attended, rate: counted === 0 ? null : attended / counted },
    callUps,
    callUpsAccepted: accepted,
  };
}

const STATS: TeamStats = {
  teamId: 41,
  sessions: 20,
  attendance: { counted: 60, attended: 52, rate: 52 / 60 },
  players: [
    player(1, 'Lucía M.', 1, 20, 17),
    player(2, 'Daniela G.', 9, 20, 12, 6, 2),
    player(3, 'Sara M.', 11, 20, 13),
    player(4, 'Nueva P.', 12, 0, 0, 0, 0),
  ],
};

describe('TeamAttendance', () => {
  let http: HttpTestingController | undefined;

  async function render(stats: TeamStats | null) {
    TestBed.configureTestingModule({
      imports: [TeamAttendance],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(TeamAttendance);
    fixture.componentRef.setInput('teamId', 41);
    await fixture.whenStable();
    const request = http.expectOne('/api/v1/teams/41/stats');
    if (stats) request.flush(stats);
    else request.flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  afterEach(() => http?.verify());

  it('calcula el porcentaje y marca por debajo del 70 %', () => {
    expect(percent({ counted: 10, attended: 7, rate: 0.7 })).toBe('70 %');
    expect(percent({ counted: 0, attended: 0, rate: null })).toBe('Sin datos');
    expect(isLow({ counted: 10, attended: 7, rate: 0.7 })).toBe(false);
    expect(isLow({ counted: 10, attended: 6, rate: 0.6 })).toBe(true);
    expect(isLow({ counted: 0, attended: 0, rate: null })).toBe(false);
  });

  it('enseña el equipo y cada jugador por dorsal, con «Baja asistencia» si baja del 70 %', async () => {
    const page = await render(STATS);

    expect(page.querySelector('.attendance__total')?.textContent?.trim()).toBe('87 %');
    expect(page.querySelector('.attendance__team')?.textContent).toContain(
      '20 entrenamientos con lista pasada; los cancelados no cuentan.',
    );
    const rows = Array.from(page.querySelectorAll('.attendance__player'));
    expect(rows.map((row) => row.querySelector('.attendance__shirt')?.textContent)).toEqual([
      '1',
      '9',
      '11',
      '12',
    ]);
    expect(rows[0].textContent).toContain('85 %');
    expect(rows[0].textContent).toContain('Convocatorias aceptadas: 7 de 7');
    expect(rows[0].querySelector('.attendance__badge')).toBeNull();
    expect(rows[1].querySelector('.attendance__badge')?.textContent).toBe('Baja asistencia');
    expect(rows[1].textContent).toContain('Convocatorias aceptadas: 2 de 6');
    expect(rows[2].textContent).toContain('65 %');
    expect(rows[2].classList).toContain('attendance__player--low');
    expect(rows[3].textContent).toContain('Sin datos');
    expect(rows[3].querySelector('.attendance__badge')).toBeNull();
  });

  it('avisa si no se puede cargar', async () => {
    const page = await render(null);
    expect(page.textContent).toContain('No se ha podido cargar la asistencia.');
  });
});
