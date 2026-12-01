import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { CLUB_INFO } from '../club/club-info';
import { Cookies } from './cookies/cookies';
import { LegalNotice } from './legal-notice/legal-notice';
import { LEGAL_UPDATED } from './legal-updated';
import { Privacy } from './privacy/privacy';

describe('Páginas legales', () => {
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'privacidad', component: Privacy },
          { path: 'aviso-legal', component: LegalNotice },
          { path: 'cookies', component: Cookies },
        ]),
      ],
    });
    harness = await RouterTestingHarness.create();
  });

  function page(): HTMLElement {
    return harness.routeNativeElement as HTMLElement;
  }

  function headings(): string[] {
    return Array.from(page().querySelectorAll('h2'), (h) => h.textContent?.trim() ?? '');
  }

  it('la política de privacidad explica los datos de los menores y el consentimiento de imagen', async () => {
    await harness.navigateByUrl('/privacidad');

    expect(page().querySelector('h1')?.textContent).toBe('Política de privacidad');
    expect(headings()).toContain('Menores y consentimiento de imagen');
    expect(page().textContent).toContain('es el tutor quien da el consentimiento de imagen');
    expect(page().textContent).toContain('La fecha de nacimiento no se publica nunca');
    expect(page().querySelector('a[href^="mailto:"]')?.getAttribute('href')).toBe(
      `mailto:${CLUB_INFO.email}`,
    );
  });

  it('enseña la fecha de la última actualización', async () => {
    await harness.navigateByUrl('/privacidad');

    const time = page().querySelector('time');
    expect(time?.getAttribute('datetime')).toBe(LEGAL_UPDATED);
    expect(time?.textContent).toBe('30 de noviembre de 2026');
  });

  it('el aviso legal dice que el club es ficticio', async () => {
    await harness.navigateByUrl('/aviso-legal');

    expect(page().querySelector('h1')?.textContent).toBe('Aviso legal');
    expect(headings()).toEqual([
      'Un club ficticio',
      'Titular',
      'Objeto de la web',
      'Contenidos y enlaces',
    ]);
    const links = Array.from(page().querySelectorAll('a'), (a) => a.getAttribute('href'));
    expect(links).toEqual(['/privacidad', '/cookies']);
  });

  it('la política de cookies lista solo la cookie técnica del panel', async () => {
    await harness.navigateByUrl('/cookies');

    expect(page().querySelector('h1')?.textContent).toBe('Política de cookies');
    const cookies = Array.from(page().querySelectorAll('tbody th'), (th) => th.textContent);
    expect(cookies).toEqual(['refresh_token']);
    expect(page().textContent).toContain('localStorage');
  });
});
