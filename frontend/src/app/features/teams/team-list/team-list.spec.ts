import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Category, Gender, Season } from '../../configuration/configuration.models';
import { TeamSummary } from '../teams.models';
import { PublicTeamList, groupByCategory } from './team-list';

const SEASONS: Season[] = [
  { id: 1, name: '2025-26', startDate: '2025-09-01', endDate: '2026-06-30', active: false },
  { id: 2, name: '2026-27', startDate: '2026-09-01', endDate: '2027-06-30', active: true },
];

function category(id: number, name: string, gender: Gender, sortOrder: number): Category {
  return { id, name, gender, sortOrder };
}

function team(id: number, cat: Category, crestUrl: string | null = null): TeamSummary {
  return { id, name: 'Los Chicharros V.C.', ownClub: true, crestUrl, category: cat, seasonId: 2 };
}

const SENIOR_F = category(9, 'Sénior', 'FEMALE', 5);
const ALEVIN_M = category(1, 'Alevín', 'MALE', 1);
const ALEVIN_F = category(2, 'Alevín', 'FEMALE', 1);

describe('groupByCategory', () => {
  it('agrupa por categoría de alevín a sénior', () => {
    const groups = groupByCategory([team(3, SENIOR_F), team(1, ALEVIN_M), team(2, ALEVIN_F)]);
    expect(groups.map((g) => [g.name, g.teams.map((t) => t.id)])).toEqual([
      ['Alevín', [2, 1]],
      ['Sénior', [3]],
    ]);
  });
});

describe('PublicTeamList', () => {
  let http: HttpTestingController;

  async function render() {
    TestBed.configureTestingModule({
      imports: [PublicTeamList],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(PublicTeamList);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('enseña los equipos del club de la temporada activa', async () => {
    const { fixture, page } = await render();
    expect(page.querySelector('[role=status]')?.textContent).toContain('Cargando');

    http.expectOne('/api/v1/seasons').flush(SEASONS);
    const request = http.expectOne((r) => r.url === '/api/v1/teams');
    expect(request.request.params.get('seasonId')).toBe('2');
    expect(request.request.params.get('ownClub')).toBe('true');
    request.flush([team(3, SENIOR_F, '/api/images/teams/s.png'), team(1, ALEVIN_M)]);
    await fixture.whenStable();

    expect(page.querySelector('.lead')?.textContent).toBe('Temporada 2026-27');
    expect(Array.from(page.querySelectorAll('h2')).map((h) => h.textContent)).toEqual([
      'Alevín',
      'Sénior',
    ]);
    const links = Array.from(page.querySelectorAll('a'));
    expect(links.map((a) => [a.textContent?.trim(), a.getAttribute('href')])).toEqual([
      ['Alevín masculina', '/equipos/1'],
      ['Sénior femenina', '/equipos/3'],
    ]);
    const crests = Array.from(page.querySelectorAll('img')).map((i) => i.getAttribute('src'));
    expect(crests).toEqual(['/escudo.svg', '/api/images/teams/s.png']);
  });

  it('avisa si no hay temporada activa o equipos', async () => {
    const { fixture, page } = await render();
    http.expectOne('/api/v1/seasons').flush([{ ...SEASONS[0] }]);
    await fixture.whenStable();

    expect(page.textContent).toContain('Todavía no hay equipos publicados');
  });

  it('avisa si la API falla', async () => {
    const { fixture, page } = await render();
    http
      .expectOne('/api/v1/seasons')
      .flush({ status: 500 }, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'No se han podido cargar los equipos.',
    );
  });
});
