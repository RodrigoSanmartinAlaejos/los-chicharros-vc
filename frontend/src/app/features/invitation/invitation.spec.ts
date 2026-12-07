import { Location } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { fakeAccessToken } from '../../core/auth/auth.testing';
import { INVALID_LINK, Invitation } from './invitation';

@Component({ template: '' })
class Empty {}

const ACCEPT = '/api/v1/auth/invitation/accept';
const PASSWORD = 'una-frase-bastante-larga';

describe('Invitation', () => {
  let http: HttpTestingController;

  async function render(url = '/invitacion?token=abc123') {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'invitacion', component: Invitation },
          { path: '**', component: Empty },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    await TestBed.inject(Router).navigateByUrl(url);
    const fixture = TestBed.createComponent(Invitation);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function fill(page: HTMLElement, password: string, repeat = password) {
    for (const [selector, value] of [
      ['#invitation-password', password],
      ['#invitation-repeat', repeat],
    ]) {
      const input = page.querySelector(selector) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
  }

  afterEach(() => http?.verify());

  it('quita el token de la dirección y no deja indexar ni mandar la URL a otros', async () => {
    await render();

    expect(TestBed.inject(Location).path()).toBe('/invitacion');
    const meta = TestBed.inject(Meta);
    expect(meta.getTag('name="robots"')?.content).toBe('noindex, nofollow');
    expect(meta.getTag('name="referrer"')?.content).toBe('no-referrer');
  });

  it('crea la contraseña, inicia la sesión y va al destino de sus roles', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD);
    const request = http.expectOne(ACCEPT);
    expect(request.request.body).toEqual({ token: 'abc123', password: PASSWORD });
    request.flush({
      accessToken: fakeAccessToken('javi@correo.example', ['MEMBER']),
      expiresIn: 900,
    });
    await fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/mi-area');
  });

  it('pide 12 caracteres y que las dos contraseñas coincidan antes de enviar', async () => {
    const { fixture, page } = await render();

    fill(page, 'corta');
    fixture.detectChanges();
    expect(page.querySelector('#invitation-password-error')?.textContent).toContain(
      '12 caracteres o más',
    );

    fill(page, PASSWORD, 'otra-frase-bastante-larga');
    fixture.detectChanges();
    expect(page.querySelector('#invitation-repeat-error')?.textContent).toContain('no coinciden');
    http.expectNone(ACCEPT);
  });

  it('muestra el error de la contraseña junto al campo', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD);
    http
      .expectOne(ACCEPT)
      .flush(
        { status: 400, errors: [{ field: 'password', message: 'Contraseña no válida' }] },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();

    expect(page.querySelector('#invitation-password-error')?.textContent).toContain(
      'Contraseña no válida',
    );
    expect(page.querySelector('form')).toBeTruthy();
  });

  it('pide una invitación nueva si el enlace no sirve', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD);
    http
      .expectOne(ACCEPT)
      .flush(
        { status: 400, errors: [{ field: 'token', message: 'El enlace no sirve' }] },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();

    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('[role="alert"]')?.textContent).toContain(INVALID_LINK);
    expect(page.textContent).toContain('invitación nueva');
  });

  it('sin token en el enlace, avisa sin enseñar el formulario', async () => {
    const { page } = await render('/invitacion');

    expect(page.querySelector('form')).toBeNull();
    expect(page.textContent).toContain(INVALID_LINK);
  });
});
