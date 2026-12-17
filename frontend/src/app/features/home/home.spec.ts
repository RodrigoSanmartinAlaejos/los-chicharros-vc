import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { clubToday } from '../../shared/club-time';
import { Match } from '../matches/matches.models';
import { NewsSummary } from '../news/news.models';
import { Home } from './home';

const CATEGORY = { id: 4, name: 'Cadete', gender: 'FEMALE' as const, sortOrder: 4 };

function team(id: number, name: string, ownClub = false) {
  return { id, name, ownClub, crestUrl: null, category: CATEGORY, seasonId: 1 };
}

function match(id: number, overrides: Partial<Match> = {}): Match {
  return {
    id,
    matchdayId: 5,
    matchdayNumber: 5,
    competitionId: 1,
    homeTeam: team(1, 'Los Chicharros V.C.', true),
    awayTeam: team(2, 'Vóley Barlovento'),
    venue: { id: 1, name: 'Pabellón del Puerto', address: '', latitude: null, longitude: null },
    startsAt: '2026-11-21T17:30:00Z',
    status: 'SCHEDULED',
    homeSets: null,
    awaySets: null,
    sets: [],
    forfeitedTeamId: null,
    ...overrides,
  } as Match;
}

function news(id: number, title: string): NewsSummary {
  return {
    id,
    title,
    slug: `noticia-${id}`,
    summary: `Resumen ${id}`,
    imageUrl: null,
    type: 'MATCH_REPORT',
    featured: false,
    publishedAt: '2026-11-14T10:00:00Z',
  };
}

function apiPage<T>(content: T[]) {
  return { content, page: 0, size: 5, totalElements: content.length, totalPages: 1 };
}

describe('Home', () => {
  let http: HttpTestingController;

  async function render() {
    TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Home);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function respond(news: NewsSummary[], upcoming: Match[], results: Match[]) {
    const newsRequest = http.expectOne((r) => r.url === '/api/v1/news');
    expect(newsRequest.request.params.getAll('sort')).toEqual([
      'featured,desc',
      'publishedAt,desc',
    ]);
    expect(newsRequest.request.params.get('size')).toBe('3');
    newsRequest.flush(apiPage(news));

    const matches = http.match((r) => r.url === '/api/v1/matches');
    expect(matches).toHaveLength(2);
    const [next, last] = matches;
    expect(next.request.params.get('ownClub')).toBe('true');
    expect(next.request.params.get('status')).toBe('SCHEDULED');
    expect(next.request.params.get('from')).toBe(clubToday());
    expect(next.request.params.get('sort')).toBe('startsAt,asc');
    expect(next.request.params.get('size')).toBe('5');
    expect(last.request.params.get('ownClub')).toBe('true');
    expect(last.request.params.getAll('status')).toEqual(['FINISHED', 'FORFEITED']);
    expect(last.request.params.get('to')).toBe(clubToday());
    expect(last.request.params.get('sort')).toBe('startsAt,desc');
    next.flush(apiPage(upcoming));
    last.flush(apiPage(results));
  }

  afterEach(() => {
    http.verify();
    for (const tag of Array.from(document.head.querySelectorAll('meta'))) {
      tag.remove();
    }
  });

  it('enseña la noticia principal, más noticias, próximos partidos y resultados', async () => {
    const { fixture, page } = await render();
    respond(
      [news(1, 'Las cadetes remontan'), news(2, 'Puertas abiertas'), news(3, 'Nuevo horario')],
      [match(10)],
      [
        match(20, {
          homeTeam: team(3, 'Club Voleibol Tabaiba'),
          awayTeam: team(1, 'Los Chicharros V.C.', true),
          venue: null,
          status: 'FINISHED',
          homeSets: 1,
          awaySets: 3,
          startsAt: '2026-11-14T18:00:00Z',
        }),
        match(21, {
          homeTeam: team(1, 'Los Chicharros V.C.', true),
          awayTeam: team(4, 'Roque Vóley'),
          venue: null,
          status: 'FORFEITED',
          homeSets: 3,
          awaySets: 0,
          forfeitedTeamId: 4,
          startsAt: '2026-11-07T18:00:00Z',
        }),
      ],
    );
    await fixture.whenStable();

    const cards = page.querySelectorAll('cv-news-card');
    expect(cards).toHaveLength(3);
    expect(cards[0].classList).toContain('large');
    expect(cards[0].querySelector('h3')?.textContent?.trim()).toBe('Las cadetes remontan');
    expect(cards[1].classList).toContain('compact');

    const fixtureRow = page.querySelector('.fixture') as HTMLElement;
    expect(
      fixtureRow.querySelector('.fixture__when')?.textContent?.replace(/\s+/g, ' ').trim(),
    ).toBe('21 nov 17:30');
    expect(fixtureRow.textContent).toContain('Cadete femenina · J5');
    expect(fixtureRow.textContent).toContain('Pabellón del Puerto');
    expect(fixtureRow.querySelector('.team--own')?.textContent).toBe('Los Chicharros V.C.');

    const result = page.querySelector('.result') as HTMLElement;
    const winner = result.querySelector('.result__row--winner') as HTMLElement;
    expect(winner.textContent?.replace(/\s+/g, ' ').trim()).toBe('Los Chicharros V.C. 3 sets');
    expect(result.textContent).toContain('Cadete femenina · J5 · 14 nov');
    expect(result.querySelector('.result__forfeit')).toBeNull();
    // Una incomparecencia dice quién no se presentó (H41)
    expect(
      page.querySelectorAll('.result')[1].querySelector('.result__forfeit')?.textContent,
    ).toContain('Incomparecencia: Roque Vóley no se presentó');
    expect(page.querySelector('.welcome')).toBeNull();
  });

  it('pone el título y la descripción del club para compartir la portada', async () => {
    await render();
    respond([], [], []);
    const meta = TestBed.inject(Meta);

    expect(meta.getTag('property="og:title"')?.content).toBe('Los Chicharros V.C.');
    expect(meta.getTag('property="og:description"')?.content).toContain('Club de voleibol');
    expect(meta.getTag('property="og:url"')?.content).toBe(`${location.origin}/`);
  });

  it('da la bienvenida si aún no hay noticias ni partidos', async () => {
    const { fixture, page } = await render();
    respond([], [], []);
    await fixture.whenStable();

    expect(page.querySelector('.welcome')?.textContent).toContain(
      'Todavía no hay noticias ni partidos publicados.',
    );
    expect(page.querySelector('.home')).toBeNull();
  });

  it('si solo falta algo, lo dice en su sección y enseña el resto', async () => {
    const { fixture, page } = await render();
    http.expectOne((r) => r.url === '/api/v1/news').flush(apiPage([]));
    const [next, last] = http.match((r) => r.url === '/api/v1/matches');
    next.flush(apiPage([match(10)]));
    last.flush({ status: 500 }, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(page.textContent).toContain('Todavía no hay noticias publicadas.');
    expect(page.querySelectorAll('.fixture')).toHaveLength(1);
    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'No se han podido cargar los resultados.',
    );
    expect(page.textContent).not.toContain('Más noticias');
  });
});
