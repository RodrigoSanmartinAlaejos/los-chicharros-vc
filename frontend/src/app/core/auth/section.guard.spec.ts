import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Location } from '@angular/common';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { managementGuard, sectionGuard } from './auth.guard';
import { AuthService } from './auth.service';
import { fakeAccessToken } from './auth.testing';
import { Role } from './roles';

@Component({ template: 'sección' })
class Section {}

@Component({ template: 'sin acceso' })
class Denied {}

describe('sectionGuard', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          {
            path: 'gestion',
            canActivate: [managementGuard],
            canActivateChild: [sectionGuard],
            children: [
              { path: 'sin-acceso', component: Denied },
              { path: 'inicio', component: Section },
              { path: 'configuracion', component: Section },
              { path: 'noticias', component: Section },
              { path: 'competiciones', component: Section },
              { path: 'competiciones/:id/clasificacion', component: Section },
              { path: 'usuarios/:id', component: Section },
            ],
          },
        ]),
      ],
    });
  });

  function signIn(roles: Role[]) {
    TestBed.inject(AuthService).login('cuenta@loschicharros.example', 'secreta').subscribe();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/v1/auth/login')
      .flush({
        accessToken: fakeAccessToken('cuenta@loschicharros.example', roles),
        expiresIn: 900,
      });
  }

  let harness: RouterTestingHarness | undefined;

  afterEach(() => (harness = undefined));

  async function open(url: string) {
    harness ??= await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    return {
      // La barra de direcciones: con skipLocationChange no cambia aunque se vea otra página
      url: TestBed.inject(Location).path(),
      text: (harness.routeNativeElement as HTMLElement).textContent,
    };
  }

  it('enseña «sin acceso» al coordinador que abre la configuración, sin llevarle a otra URL', async () => {
    signIn(['COORDINATOR']);
    await open('/gestion/competiciones');

    const page = await open('/gestion/configuracion');

    expect(page.text).toBe('sin acceso');
    expect(page.url).not.toBe('/gestion/sin-acceso');
  });

  it('deja al coordinador en Competiciones y en la clasificación, que solo se lee (H39)', async () => {
    signIn(['COORDINATOR']);

    expect((await open('/gestion/competiciones')).text).toBe('sección');
    expect((await open('/gestion/competiciones/3/clasificacion')).text).toBe('sección');
    expect((await open('/gestion/usuarios/7')).text).toBe('sin acceso');
  });

  it('cubre las subrutas de una sección y deja pasar al administrador', async () => {
    signIn(['COMMUNICATIONS']);
    expect((await open('/gestion/noticias')).text).toBe('sección');
    expect((await open('/gestion/usuarios/7')).text).toBe('sin acceso');
    expect((await open('/gestion/inicio')).text).toBe('sección');
  });

  it('deja pasar al administrador a todo', async () => {
    signIn(['ADMIN']);
    expect((await open('/gestion/configuracion')).text).toBe('sección');
    expect((await open('/gestion/competiciones/3/clasificacion')).text).toBe('sección');
  });
});
