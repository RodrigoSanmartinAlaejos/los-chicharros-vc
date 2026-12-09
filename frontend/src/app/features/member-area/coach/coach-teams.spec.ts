import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TeamSummary } from '../../teams/teams.models';
import { MyTeam } from '../me.api';
import { CoachTeams } from './coach-teams';

const team = (id: number, name: string): TeamSummary => ({
  id,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id, name, gender: 'FEMALE', sortOrder: id },
  seasonId: 1,
});

const ME = { id: 13, displayName: 'Marta L.', photoUrl: null };

describe('CoachTeams', () => {
  let http: HttpTestingController;

  async function render(teams: MyTeam[]) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(CoachTeams);
    http.expectOne('/api/v1/me/teams').flush(teams);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  afterEach(() => http.verify());

  it('enseña solo los equipos que entreno, con el enlace a su plantilla', async () => {
    const page = await render([
      { team: team(41, 'Cadete'), person: ME, type: 'COACH', mine: true, shirtNumber: null },
      { team: team(42, 'Sénior'), person: ME, type: 'PLAYER', mine: true, shirtNumber: 4 },
      {
        team: team(43, 'Infantil'),
        person: { id: 36, displayName: 'Nerea G.', photoUrl: null },
        type: 'PLAYER',
        mine: false,
        shirtNumber: 1,
      },
    ]);

    const rows = page.querySelectorAll('.team');
    expect(rows.length).toBe(1);
    expect(rows[0].querySelector('.team__name')?.textContent).toBe('Cadete femenina');
    expect(rows[0].querySelector('a')?.getAttribute('href')).toBe('/mi-area/equipos/41');
  });

  it('lo explica si esta temporada no entreno ninguno', async () => {
    const page = await render([]);

    expect(page.querySelector('.state')?.textContent).toContain('no entrenas ningún equipo');
  });
});
