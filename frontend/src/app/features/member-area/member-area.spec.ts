import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { fakeAccessToken } from '../../core/auth/auth.testing';
import { Role } from '../../core/auth/roles';
import { Match } from '../matches/matches.models';
import { TeamSummary } from '../teams/teams.models';
import { Announcement } from '../../shared/announcements/announcements.api';
import { Me, MyCallUp, MyMatch, MyTeam } from './me.api';
import { MemberArea } from './member-area';

@Component({ template: '' })
class Empty {}

const INFANTIL: TeamSummary = {
  id: 19,
  name: 'Los Chicharros V.C.',
  ownClub: true,
  crestUrl: null,
  category: { id: 4, name: 'Infantil', gender: 'FEMALE', sortOrder: 4 },
  seasonId: 1,
};
const JUVENIL: TeamSummary = {
  ...INFANTIL,
  id: 47,
  category: { id: 8, name: 'Juvenil', gender: 'FEMALE', sortOrder: 8 },
};
const RIVAL: TeamSummary = { ...INFANTIL, id: 30, name: 'Roque Vóley', ownClub: false };
const NEREA = { id: 36, displayName: 'Nerea G.', photoUrl: null };
const ATTENERI = { id: 86, displayName: 'Atteneri G.', photoUrl: null };
const EDUARDO = { id: 97, displayName: 'Eduardo G.', photoUrl: null };

function me(firstName: string | null): Me {
  return {
    id: 2,
    email: 'tutor@demo.loschicharros.test',
    roles: ['MEMBER', 'GUARDIAN'],
    person:
      firstName === null
        ? null
        : {
            id: 97,
            firstName,
            lastName: 'García Linares',
            birthDate: '1990-11-21',
            phone: null,
            imageConsent: false,
            photoUrl: null,
          },
    deletionRequestedAt: null,
  };
}

function match(id: number, home: TeamSummary, away: TeamSummary, startsAt: string): Match {
  return {
    id,
    matchdayId: 1,
    matchdayNumber: 5,
    competitionId: 1,
    homeTeam: home,
    awayTeam: away,
    venue: { id: 1, name: 'Pab. La Marina', address: '', latitude: null, longitude: null },
    startsAt,
    status: 'SCHEDULED',
    homeSets: null,
    awaySets: null,
    sets: [],
    forfeitedTeamId: null,
  };
}

describe('MemberArea', () => {
  let http: HttpTestingController;

  async function render(
    roles: Role[],
    data: {
      me?: Me;
      teams?: MyTeam[];
      matches?: MyMatch[];
      announcements?: Announcement[];
      callUps?: MyCallUp[];
      fail?: boolean;
    } = {},
  ) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '**', component: Empty }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    TestBed.inject(AuthService).login('tutor@demo.loschicharros.test', 'secreta').subscribe();
    http.expectOne('/api/v1/auth/login').flush({
      accessToken: fakeAccessToken('tutor@demo.loschicharros.test', roles),
      expiresIn: 900,
    });
    const fixture = TestBed.createComponent(MemberArea);
    http.expectOne('/api/v1/me').flush(data.me ?? me('Eduardo'));
    const teams = http.expectOne('/api/v1/me/teams');
    if (data.fail) {
      teams.flush(null, { status: 500, statusText: 'Error' });
    } else {
      teams.flush(data.teams ?? []);
    }
    const matches = http.expectOne((r) => r.url === '/api/v1/me/matches');
    expect(matches.request.params.get('limit')).toBe('5');
    if (!matches.cancelled) {
      matches.flush(data.matches ?? []);
    }
    const announcements = http.expectOne((r) => r.url === '/api/v1/me/announcements');
    expect(announcements.request.params.get('size')).toBe('3');
    const content = data.announcements ?? [];
    announcements.flush({
      content,
      page: 0,
      size: 3,
      totalElements: content.length,
      totalPages: 1,
    });
    const callUps = http.expectOne((r) => r.url === '/api/v1/me/call-ups');
    expect(callUps.request.params.get('status')).toBe('pending');
    callUps.flush(data.callUps ?? []);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('saluda por el nombre con los roles encima y no enlaza el panel a un socio', async () => {
    const { page } = await render(['MEMBER', 'GUARDIAN']);

    expect(page.querySelector('h1')?.textContent?.trim()).toBe('Hola, Eduardo');
    expect(page.querySelector('.member-area__roles')?.textContent).toBe('Socio y tutor');
    expect(page.querySelector('a[href="/gestion"]')).toBeNull();
  });

  it('enseña los últimos avisos, con el menor por el que llegan (H35)', async () => {
    const { page } = await render(['MEMBER', 'GUARDIAN'], {
      announcements: [
        {
          id: 3,
          audience: 'TEAM',
          team: INFANTIL,
          recipient: null,
          title: 'Convocatoria del sábado',
          body: 'A las 9:30 en el pabellón.',
          author: 'Marta L.',
          publishedAt: '2026-12-02T10:00:00Z',
          forPerson: NEREA,
        },
        {
          id: 2,
          audience: 'CLUB',
          team: null,
          recipient: null,
          title: 'Asamblea de socios',
          body: 'El jueves a las 19:00.',
          author: 'Comunicación',
          publishedAt: '2026-11-28T10:00:00Z',
          forPerson: null,
        },
      ],
    });

    const items = Array.from(page.querySelectorAll('.announcement-row'));
    expect(items.map((i) => i.querySelector('h3')?.textContent?.trim())).toEqual([
      'Convocatoria del sábado',
      'Asamblea de socios',
    ]);
    expect(
      items[0].querySelector('.announcement__meta')?.textContent?.replace(/\s+/g, ' ').trim(),
    ).toBe('Infantil femenina · para Nerea G. · Marta L. · 2 dic');
    expect(page.querySelector('a[href="/mi-area/avisos"]')?.textContent).toBe('Ver todos');
  });

  it('enseña los próximos partidos de los menores con quién juega', async () => {
    const { page } = await render(['MEMBER', 'GUARDIAN'], {
      teams: [
        { team: JUVENIL, person: ATTENERI, type: 'PLAYER', mine: false, shirtNumber: null },
        { team: INFANTIL, person: NEREA, type: 'PLAYER', mine: false, shirtNumber: 4 },
      ],
      matches: [
        { match: match(1, INFANTIL, RIVAL, '2026-12-12T10:30:00Z'), people: [NEREA] },
        {
          match: { ...match(2, RIVAL, JUVENIL, '2026-12-13T12:00:00Z'), status: 'POSTPONED' },
          people: [ATTENERI],
        },
        { match: match(3, INFANTIL, JUVENIL, '2026-12-19T17:00:00Z'), people: [NEREA, ATTENERI] },
      ],
    });

    const rows = page.querySelectorAll('.next-match');
    expect(rows).toHaveLength(3);
    expect(rows[0].querySelector('.next-match__day')?.textContent).toBe('sáb 12 dic');
    expect(rows[0].querySelector('.next-match__time')?.textContent).toBe('10:30');
    // el equipo del club, por su categoría y en negrita
    expect(rows[0].querySelector('.own')?.textContent).toBe('Infantil femenina');
    expect(rows[0].textContent).toContain('Roque Vóley');
    expect(rows[0].querySelector('.meta')?.textContent?.trim()).toBe(
      'Pab. La Marina · juega Nerea',
    );
    expect(rows[1].textContent).toContain('Aplazado');
    expect(rows[2].querySelector('.meta')?.textContent?.trim()).toBe(
      'Pab. La Marina · juegan Nerea y Atteneri',
    );

    const teams = page.querySelectorAll('.my-team');
    expect(teams[0].textContent).toContain('Juvenil femenina');
    expect(teams[0].textContent).toContain('Atteneri G.');
    expect(teams[1].textContent).toContain('Nerea G. · dorsal 4');
  });

  it('no dice quién juega en los partidos propios', async () => {
    const { page } = await render(['MEMBER'], {
      teams: [{ team: INFANTIL, person: EDUARDO, type: 'COACH', mine: true, shirtNumber: null }],
      matches: [{ match: match(1, RIVAL, INFANTIL, '2026-12-12T10:30:00Z'), people: [EDUARDO] }],
    });

    expect(page.querySelector('.next-match .meta')?.textContent?.trim()).toBe('Pab. La Marina');
    expect(page.querySelector('.my-team')?.textContent).toContain('Entrenas');
  });

  it('explica que no hay equipos esta temporada', async () => {
    const { page } = await render(['MEMBER', 'GUARDIAN']);

    expect(page.querySelector('.member-area__empty')?.textContent).toContain(
      'ni tampoco tus menores',
    );
    expect(page.querySelector('#next-matches')).toBeNull();
  });

  it('dice «Mi área» a una cuenta sin persona y enlaza el panel', async () => {
    const { page } = await render(['ADMIN'], { me: me(null) });

    expect(page.querySelector('h1')?.textContent?.trim()).toBe('Mi área');
    expect(page.querySelector('.member-area__roles')).toBeNull();
    expect(page.querySelector('a[href="/gestion"]')?.textContent?.trim()).toBe(
      'Ir al panel de gestión',
    );
  });

  it('enseña las convocatorias pendientes con quién y hasta cuándo (H45)', async () => {
    const own = {
      id: 5,
      name: 'Los Chicharros V.C.',
      ownClub: true,
      crestUrl: null,
      category: { id: 6, name: 'Cadete', gender: 'FEMALE' as const, sortOrder: 6 },
      seasonId: 2,
    };
    const callUp: MyCallUp = {
      id: 30,
      match: {
        id: 20,
        matchdayId: 1,
        matchdayNumber: 9,
        competitionId: 3,
        homeTeam: own,
        awayTeam: { ...own, id: 6, name: 'CV Alisios', ownClub: false },
        venue: null,
        startsAt: '2027-01-17T11:00:00Z',
        status: 'SCHEDULED',
        homeSets: null,
        awaySets: null,
        sets: [],
        forfeitedTeamId: null,
      },
      team: own,
      person: { id: 9, displayName: 'Lucía M.', photoUrl: null },
      mine: false,
      response: 'PENDING',
      comment: null,
      respondBy: '2027-01-15T20:00:00Z',
      respondedAt: null,
      open: true,
    };
    const { page } = await render(['MEMBER', 'GUARDIAN'], { callUps: [callUp] });

    const card = page.querySelector('.call-ups-card') as HTMLElement;
    expect(card.querySelector('h2')?.textContent).toContain('Convocatorias pendientes (1)');
    expect(card.textContent).toContain('Cadete femenina vs CV Alisios');
    expect(card.textContent).toContain('Lucía, tu menor · antes del vie 15 ene, 20:00');
    expect(card.querySelector('a')?.getAttribute('href')).toBe('/mi-area/convocatorias');
  });

  it('no enseña la tarjeta de convocatorias si no hay pendientes', async () => {
    const { page } = await render(['MEMBER']);

    expect(page.querySelector('.call-ups-card')).toBeNull();
  });

  it('deja reintentar si no se pueden cargar', async () => {
    const { fixture, page } = await render(['MEMBER'], { fail: true });
    expect(page.textContent).toContain('No se han podido cargar');

    (page.querySelector('.state .link-button') as HTMLButtonElement).click();
    http.expectOne('/api/v1/me').flush(me('Eduardo'));
    http.expectOne('/api/v1/me/teams').flush([]);
    http.expectOne((r) => r.url === '/api/v1/me/matches').flush([]);
    await fixture.whenStable();

    expect(page.querySelector('.member-area__empty')).not.toBeNull();
  });

  it('cierra la sesión también en la API y vuelve a la portada', async () => {
    const { fixture, page } = await render(['MEMBER']);

    (page.querySelector('.member-area__actions button') as HTMLButtonElement).click();
    http.expectOne('/api/v1/auth/logout').flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(false);
    expect(TestBed.inject(Router).url).toBe('/');
  });

  it('pide a los buscadores que no la indexen', async () => {
    await render(['MEMBER']);

    expect(TestBed.inject(Meta).getTag('name="robots"')?.content).toBe('noindex, nofollow');
  });
});
