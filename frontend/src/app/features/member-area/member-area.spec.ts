import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { fakeAccessToken } from '../../core/auth/auth.testing';
import { Role } from '../../core/auth/roles';
import { MemberArea } from './member-area';

@Component({ template: '' })
class Empty {}

describe('MemberArea', () => {
  let http: HttpTestingController;

  async function render(roles: Role[]) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '**', component: Empty }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    TestBed.inject(AuthService).login('socia@loschicharros.example', 'secreta').subscribe();
    http.expectOne('/api/v1/auth/login').flush({
      accessToken: fakeAccessToken('socia@loschicharros.example', roles),
      expiresIn: 900,
    });
    const fixture = TestBed.createComponent(MemberArea);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('saluda con la cuenta y no enlaza el panel a un socio', async () => {
    const { page } = await render(['MEMBER']);

    expect(page.querySelector('h1')?.textContent).toBe('Mi área');
    expect(page.textContent).toContain('socia@loschicharros.example');
    expect(page.querySelector('a[href="/gestion"]')).toBeNull();
  });

  it('enlaza el panel si la cuenta también tiene un rol de gestión', async () => {
    const { page } = await render(['COACH', 'COORDINATOR']);

    expect(page.querySelector('a[href="/gestion"]')?.textContent?.trim()).toBe(
      'Ir al panel de gestión',
    );
  });

  it('cierra la sesión también en la API y vuelve a la portada', async () => {
    const { fixture, page } = await render(['MEMBER']);

    (page.querySelector('button') as HTMLButtonElement).click();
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
