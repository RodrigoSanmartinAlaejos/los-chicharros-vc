import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { fakeAccessToken } from '../../auth/auth.testing';
import { Role } from '../../auth/roles';
import { SiteHeader } from './site-header';

@Component({ template: '' })
class Empty {}

describe('SiteHeader', () => {
  async function render(roles?: Role[]) {
    await TestBed.configureTestingModule({
      imports: [SiteHeader],
      providers: [
        provideRouter([{ path: '**', component: Empty }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    }).compileComponents();
    if (roles) {
      TestBed.inject(AuthService).login('socia@loschicharros.example', 'secreta').subscribe();
      TestBed.inject(HttpTestingController)
        .expectOne('/api/v1/auth/login')
        .flush({
          accessToken: fakeAccessToken('socia@loschicharros.example', roles),
          expiresIn: 900,
        });
    }
    const fixture = TestBed.createComponent(SiteHeader);
    await fixture.whenStable();
    return fixture;
  }

  it('enlaza las cinco secciones del menú principal y, sin sesión, el login', async () => {
    const fixture = await render();
    const links = (fixture.nativeElement as HTMLElement).querySelectorAll('nav a');

    expect(Array.from(links, (a) => a.textContent?.trim())).toEqual([
      'Noticias',
      'Equipos',
      'Calendario',
      'Clasificación',
      'Club',
      'Entrar',
    ]);
    expect(links[5].getAttribute('href')).toBe('/login');
  });

  it('con sesión enlaza «Mi área» al destino de sus roles', async () => {
    const member = await render(['MEMBER']);
    const link = (member.nativeElement as HTMLElement).querySelector('.site-header__session a');

    expect(link?.textContent?.trim()).toBe('Mi área');
    expect(link?.getAttribute('href')).toBe('/mi-area');
  });

  it('con un rol de gestión «Mi área» lleva al panel', async () => {
    const admin = await render(['ADMIN']);
    const link = (admin.nativeElement as HTMLElement).querySelector('.site-header__session a');

    expect(link?.getAttribute('href')).toBe('/gestion');
  });

  it('abre y cierra el menú con el botón y lo anuncia con aria-expanded', async () => {
    const fixture = await render();
    const page = fixture.nativeElement as HTMLElement;
    const toggle = page.querySelector('button') as HTMLButtonElement;

    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(toggle.textContent).toContain('Abrir menú');

    toggle.click();
    await fixture.whenStable();

    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(toggle.textContent).toContain('Cerrar menú');
    expect(page.querySelector('nav')?.classList).toContain('site-header__nav--open');
  });

  it('cierra el menú al elegir una sección', async () => {
    const fixture = await render();
    const page = fixture.nativeElement as HTMLElement;
    (page.querySelector('button') as HTMLButtonElement).click();
    await fixture.whenStable();

    (page.querySelector('nav a') as HTMLAnchorElement).click();
    await fixture.whenStable();

    expect(page.querySelector('button')?.getAttribute('aria-expanded')).toBe('false');
  });
});
