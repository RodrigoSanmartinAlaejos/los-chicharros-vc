import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RESPONSE_INIT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta, Title } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Membership, Team } from '../teams.models';
import { TeamDetail } from './team-detail';

function member(
  id: number,
  name: string,
  type: Membership['type'],
  shirtNumber: number | null = null,
  position: string | null = null,
  photoUrl: string | null = null,
): Membership {
  return { id, person: { id, displayName: name, photoUrl }, type, shirtNumber, position };
}

const TEAM: Team = {
  id: 7,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 4, name: 'Cadete', gender: 'FEMALE', sortOrder: 3 },
  seasonId: 2,
  coaches: [member(1, 'Marta L.', 'COACH')],
  players: [
    member(2, 'Carla R.', 'PLAYER', 4, 'receptor'),
    member(3, 'Lucía M.', 'PLAYER', 1, 'colocador', '/api/images/people/lucia.jpg'),
    member(4, 'Irene T.', 'PLAYER', null),
  ],
};

describe('TeamDetail', () => {
  let http: HttpTestingController;
  let response: { status?: number };

  async function open(id: string) {
    response = {};
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'equipos/:id', component: TeamDetail }]),
        { provide: RESPONSE_INIT, useValue: response },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(`/equipos/${id}`);
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  function respond(team: Team) {
    http.expectOne('/api/v1/teams/7').flush(team);
    http
      .expectOne('/api/v1/seasons')
      .flush([
        { id: 2, name: '2026-27', startDate: '2026-09-01', endDate: '2027-06-30', active: true },
      ]);
    const competitions = http.expectOne((r) => r.url === '/api/v1/competitions');
    expect(competitions.request.params.get('seasonId')).toBe('2');
    expect(competitions.request.params.get('categoryId')).toBe('4');
    competitions.flush([{ id: 1, name: 'Liga Insular Cadete' }]);
  }

  afterEach(() => http.verify());

  it('enseña el equipo con entrenadores aparte y jugadores por dorsal', async () => {
    const { harness, page } = await open('7');
    respond(TEAM);
    harness.detectChanges();

    expect(page.querySelector('h1')?.textContent).toBe('Cadete femenina');
    expect(page.querySelector('.header__subtitle')?.textContent).toBe(
      'Temporada 2026-27 · Liga Insular Cadete',
    );
    expect(page.querySelector('[aria-current=page]')?.textContent).toBe('Cadete femenina');

    const coaches = page.querySelectorAll('section')[0];
    expect(coaches.querySelector('h2')?.textContent).toBe('Entrenadores');
    expect(coaches.textContent).toContain('Marta L.');

    const players = Array.from(page.querySelectorAll('section')[1].querySelectorAll('li'));
    expect(players.map((li) => li.textContent?.replace(/\s+/g, ' ').trim())).toEqual([
      'Dorsal 1 Lucía M. Colocador',
      'Dorsal 4 Carla R. Receptor',
      'Irene T.',
    ]);
    // Foto solo de quien dio su consentimiento (la API ya la quita); si no, avatar genérico
    expect(players[0].querySelector('img')?.getAttribute('src')).toBe(
      '/api/images/people/lucia.jpg',
    );
    expect(players[1].querySelector('img')).toBeNull();
    expect(players[1].querySelector('.avatar--generic')).not.toBeNull();

    expect(page.querySelector('a.button--primary')?.getAttribute('href')).toBe(
      '/calendario?equipo=7',
    );
    expect(page.querySelector('.actions a:last-child')?.getAttribute('href')).toBe(
      '/clasificacion/1',
    );
    expect(TestBed.inject(Title).getTitle()).toBe('Cadete femenina · Los Chicharros V.C.');
    expect(TestBed.inject(Meta).getTag('name="description"')?.content).toContain(
      'equipo cadete femenina',
    );
    expect(response.status).toBeUndefined();
  });

  it('avisa si la plantilla está vacía', async () => {
    const { harness, page } = await open('7');
    respond({ ...TEAM, players: [], coaches: [] });
    harness.detectChanges();

    expect(page.textContent).toContain('La plantilla de este equipo aún no está publicada.');
    expect(page.textContent).not.toContain('Entrenadores');
  });

  it('enseña la racha del equipo, y nada si aún no ha jugado (H52)', async () => {
    const { harness, page } = await open('7');
    respond({ ...TEAM, form: ['W', 'W', 'L'] });
    harness.detectChanges();

    const form = page.querySelector('.header__form');
    expect(form?.querySelector('.header__form-label')?.textContent).toBe('Racha');
    expect(form?.querySelector('[role="img"]')?.getAttribute('aria-label')).toBe(
      'Racha, del más reciente al más antiguo: ganado, ganado, perdido',
    );
  });

  it('sin partidos jugados no enseña la racha', async () => {
    const { harness, page } = await open('7');
    respond({ ...TEAM, form: [] });
    harness.detectChanges();

    expect(page.querySelector('.header__form')).toBeNull();
  });

  it('responde 404 a un rival o a un equipo que no existe', async () => {
    const { harness, page } = await open('7');
    http.expectOne('/api/v1/teams/7').flush({ ...TEAM, ownClub: false });
    harness.detectChanges();

    expect(page.querySelector('h1')?.textContent).toBe('Este equipo no existe');
    expect(response.status).toBe(404);

    await harness.navigateByUrl('/equipos/abc');
    expect(page.querySelector('h1')?.textContent).toBe('Este equipo no existe');
  });

  it('sin temporada ni competición enseña el equipo igual', async () => {
    const { harness, page } = await open('7');
    http.expectOne('/api/v1/teams/7').flush(TEAM);
    http.expectOne('/api/v1/seasons').flush({}, { status: 500, statusText: 'Server Error' });
    http.expectOne((r) => r.url === '/api/v1/competitions').flush([]);
    harness.detectChanges();

    expect(page.querySelector('h1')?.textContent).toBe('Cadete femenina');
    expect(page.querySelector('.header__subtitle')).toBeNull();
  });

  it('avisa si la API falla', async () => {
    const { harness, page } = await open('7');
    http.expectOne('/api/v1/teams/7').flush({}, { status: 500, statusText: 'Server Error' });
    harness.detectChanges();

    expect(page.querySelector('[role=alert] h1')?.textContent).toBe(
      'No se ha podido cargar el equipo',
    );
    expect(response.status).toBe(503);
  });
});
