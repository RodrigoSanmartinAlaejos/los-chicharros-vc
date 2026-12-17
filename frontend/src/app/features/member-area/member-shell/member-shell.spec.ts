import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { fakeAccessToken } from '../../../core/auth/auth.testing';
import { Role } from '../../../core/auth/roles';
import { MemberShell } from './member-shell';

@Component({ template: '' })
class Empty {}

describe('MemberShell', () => {
  async function tabs(roles: Role[]): Promise<string[]> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '**', component: Empty }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    const http = TestBed.inject(HttpTestingController);
    TestBed.inject(AuthService).login('tutor@demo.loschicharros.test', 'secreta').subscribe();
    http.expectOne('/api/v1/auth/login').flush({
      accessToken: fakeAccessToken('tutor@demo.loschicharros.test', roles),
      expiresIn: 900,
    });
    const fixture = TestBed.createComponent(MemberShell);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    return Array.from(page.querySelectorAll('.tabs__link')).map((a) => a.textContent?.trim() ?? '');
  }

  it('enseña «Mis menores» solo a quien es tutor', async () => {
    expect(await tabs(['MEMBER', 'GUARDIAN'])).toEqual([
      'Inicio',
      'Convocatorias',
      'Avisos',
      'Mis menores',
      'Perfil',
    ]);
  });

  it('enseña «Mis equipos» solo a quien entrena', async () => {
    expect(await tabs(['MEMBER', 'COACH', 'GUARDIAN'])).toEqual([
      'Inicio',
      'Convocatorias',
      'Avisos',
      'Mis menores',
      'Mis equipos',
      'Perfil',
    ]);
  });

  it('no enseña «Mis menores» a un socio', async () => {
    expect(await tabs(['MEMBER'])).toEqual(['Inicio', 'Convocatorias', 'Avisos', 'Perfil']);
  });

  it('no enseña «Convocatorias» a quien solo entrena (H45)', async () => {
    expect(await tabs(['COACH'])).toEqual(['Inicio', 'Avisos', 'Mis equipos', 'Perfil']);
  });
});
