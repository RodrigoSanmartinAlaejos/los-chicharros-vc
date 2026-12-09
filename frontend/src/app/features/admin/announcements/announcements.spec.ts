import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { Role } from '../../../core/auth/roles';
import { Announcements } from './announcements';

const EMPTY = { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 };

describe('Announcements', () => {
  let http: HttpTestingController;

  async function render(roles: Role[]) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { roles: signal(roles) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Announcements);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  const options = (page: HTMLElement) =>
    Array.from(page.querySelectorAll('#announcement-target option')).map((o) =>
      o.textContent?.trim(),
    );

  afterEach(() => http.verify());

  it('a tesorería solo le deja avisar a una persona y le enseña los suyos', async () => {
    const { fixture, page } = await render(['TREASURER']);
    http.expectOne((r) => r.url === '/api/v1/announcements').flush(EMPTY);
    await fixture.whenStable();

    expect(options(page)).toEqual(['Elige a quién', 'Una persona (buscar por nombre)']);
    expect(page.querySelector('.field__hint')?.textContent).toContain('una persona');
    expect(page.textContent).toContain('Los que has publicado tú.');
    expect(page.textContent).toContain('Todavía no hay avisos.');
  });

  it('a la coordinación le deja el club, los equipos y una persona', async () => {
    const { fixture, page } = await render(['COORDINATOR']);
    http.expectOne('/api/v1/seasons').flush([{ id: 1, name: '2026-27', active: true }]);
    http
      .expectOne((r) => r.url === '/api/v1/teams')
      .flush([
        {
          id: 41,
          name: 'Los Chicharros V.C.',
          ownClub: true,
          crestUrl: null,
          category: { id: 5, name: 'Cadete', gender: 'FEMALE', sortOrder: 5 },
          seasonId: 1,
        },
      ]);
    http.expectOne((r) => r.url === '/api/v1/announcements').flush(EMPTY);
    await fixture.whenStable();

    expect(options(page)).toEqual([
      'Elige a quién',
      'Todo el club',
      'Cadete femenina',
      'Una persona (buscar por nombre)',
    ]);
    expect(page.textContent).not.toContain('Los que has publicado tú.');
  });

  it('filtra los publicados por destinatario', async () => {
    const { fixture, page } = await render(['COMMUNICATIONS']);
    http.expectOne((r) => r.url === '/api/v1/announcements').flush(EMPTY);
    await fixture.whenStable();

    const filter = page.querySelector('#announcement-filter') as HTMLSelectElement;
    filter.value = 'CLUB';
    filter.dispatchEvent(new Event('change'));
    const request = http.expectOne((r) => r.url === '/api/v1/announcements');
    expect(request.request.params.get('audience')).toBe('CLUB');
    request.flush(EMPTY);
  });
});
