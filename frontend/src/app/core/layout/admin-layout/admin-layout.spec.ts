import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { fakeAccessToken } from '../../auth/auth.testing';
import { Role } from '../../auth/roles';
import { AdminLayout } from './admin-layout';

@Component({ template: '' })
class Empty {}

describe('AdminLayout', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminLayout],
      providers: [
        provideRouter([{ path: '**', component: Empty }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    }).compileComponents();
  });

  function signIn(roles: Role[] = ['ADMIN']) {
    TestBed.inject(AuthService).login('admin@loschicharros.example', 'secreta').subscribe();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/v1/auth/login')
      .flush({
        accessToken: fakeAccessToken('admin@loschicharros.example', roles),
        expiresIn: 900,
      });
  }

  async function render() {
    const fixture = TestBed.createComponent(AdminLayout);
    await fixture.whenStable();
    return fixture;
  }

  it('enlaza las secciones del panel y deja volver a la web', async () => {
    signIn();
    const fixture = await render();
    const page = fixture.nativeElement as HTMLElement;
    const links = Array.from(page.querySelectorAll('.admin__list a'));

    expect(links.map((a) => a.textContent?.trim())).toEqual([
      'Noticias',
      'Avisos',
      'Equipos',
      'Personas',
      'Competiciones',
      'Partidos',
      'Usuarios',
      'Configuración',
    ]);
    expect(links[0].getAttribute('href')).toBe('/gestion/noticias');
    expect(page.querySelector('.admin__public-link')?.getAttribute('href')).toBe('/');
    expect(page.querySelector('main#contenido')).toBeTruthy();
    expect(page.querySelector('.admin__member-link')).toBeNull();
  });

  it('solo enseña las secciones de sus roles (H28)', async () => {
    signIn(['COORDINATOR']);
    const fixture = await render();
    const labels = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('.admin__list a'),
    ).map((link) => link.textContent?.trim());

    expect(labels).toEqual(['Avisos', 'Equipos', 'Personas', 'Competiciones', 'Partidos']);
  });

  it('a comunicación le enseña «Noticias» y «Avisos»', async () => {
    signIn(['COMMUNICATIONS']);
    const fixture = await render();
    const labels = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('.admin__list a'),
    ).map((link) => link.textContent?.trim());

    expect(labels).toEqual(['Noticias', 'Avisos']);
  });

  it('a tesorería solo le enseña «Avisos» (H34)', async () => {
    signIn(['TREASURER']);
    const fixture = await render();
    const labels = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('.admin__list a'),
    ).map((link) => link.textContent?.trim());

    expect(labels).toEqual(['Avisos']);
  });

  it('enlaza «Mi área» si la cuenta también tiene un rol personal', async () => {
    signIn(['COACH', 'COORDINATOR']);
    const fixture = await render();
    const link = (fixture.nativeElement as HTMLElement).querySelector('.admin__member-link');

    expect(link?.textContent?.trim()).toBe('Mi área');
    expect(link?.getAttribute('href')).toBe('/mi-area');
  });

  it('abre el menú en móvil y lo cierra con Escape', async () => {
    const fixture = await render();
    const page = fixture.nativeElement as HTMLElement;
    const toggle = page.querySelector('.admin__toggle') as HTMLButtonElement;

    toggle.click();
    await fixture.whenStable();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(page.querySelector('nav')?.classList).toContain('admin__sidebar--open');

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    await fixture.whenStable();
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
  });

  it('muestra quién tiene la sesión y la cierra también en la API', async () => {
    const auth = TestBed.inject(AuthService);
    signIn();
    const fixture = await render();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('.admin__session-email')?.textContent).toBe(
      'admin@loschicharros.example',
    );

    (page.querySelector('.admin__logout') as HTMLButtonElement).click();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/v1/auth/logout')
      .flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(auth.isAuthenticated()).toBe(false);
    expect(TestBed.inject(Router).url).toBe('/');
  });
});
