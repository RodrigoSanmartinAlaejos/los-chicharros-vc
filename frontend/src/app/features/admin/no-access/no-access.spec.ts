import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { fakeAccessToken } from '../../../core/auth/auth.testing';
import { Role } from '../../../core/auth/roles';
import { NoAccess } from './no-access';

describe('NoAccess', () => {
  async function render(roles: Role[]) {
    TestBed.configureTestingModule({
      imports: [NoAccess],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    TestBed.inject(AuthService).login('cuenta@loschicharros.example', 'secreta').subscribe();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/v1/auth/login')
      .flush({
        accessToken: fakeAccessToken('cuenta@loschicharros.example', roles),
        expiresIn: 900,
      });
    const fixture = TestBed.createComponent(NoAccess);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('avisa y enlaza las secciones de su rol', async () => {
    const page = await render(['COORDINATOR']);

    expect(page.querySelector('h1')?.textContent).toBe('No tienes acceso a esta sección');
    const links = Array.from(page.querySelectorAll('li a'));
    expect(links.map((link) => link.textContent?.trim())).toEqual([
      'Avisos',
      'Equipos',
      'Personas',
      'Competiciones',
      'Partidos',
    ]);
    expect(links[0].getAttribute('href')).toBe('/gestion/avisos');
  });

  it('lleva al inicio del panel a quien aún no tiene secciones', async () => {
    const page = await render([]);

    expect(page.querySelector('a')?.getAttribute('href')).toBe('/gestion/inicio');
  });
});
