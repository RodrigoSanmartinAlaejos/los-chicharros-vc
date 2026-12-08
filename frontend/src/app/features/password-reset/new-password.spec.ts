import { Location } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Meta } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';
import { INVALID_LINK, NewPassword } from './new-password';

@Component({ template: '' })
class Empty {}

const CONFIRM = '/api/v1/auth/password-reset/confirm';
const PASSWORD = 'una-frase-bastante-larga';

describe('NewPassword', () => {
  let http: HttpTestingController;

  async function render(url = '/nueva-contrasena?token=abc123') {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'nueva-contrasena', component: NewPassword },
          { path: '**', component: Empty },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    await TestBed.inject(Router).navigateByUrl(url);
    const fixture = TestBed.createComponent(NewPassword);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function fill(page: HTMLElement, password: string, repeat = password) {
    for (const [selector, value] of [
      ['#new-password-password', password],
      ['#new-password-repeat', repeat],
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

    expect(TestBed.inject(Location).path()).toBe('/nueva-contrasena');
    const meta = TestBed.inject(Meta);
    expect(meta.getTag('name="robots"')?.content).toBe('noindex, nofollow');
    expect(meta.getTag('name="referrer"')?.content).toBe('no-referrer');
  });

  it('guarda la contraseña y lleva al login con el aviso', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD);
    const request = http.expectOne(CONFIRM);
    expect(request.request.body).toEqual({ token: 'abc123', password: PASSWORD });
    request.flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/login?contrasena=cambiada');
  });

  it('pide que las dos contraseñas coincidan', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD, 'otra-frase-bastante-larga');
    fixture.detectChanges();

    expect(page.querySelector('#new-password-repeat-error')?.textContent).toContain('no coinciden');
    http.expectNone(CONFIRM);
  });

  it('si el enlace no sirve, ofrece pedir otro', async () => {
    const { fixture, page } = await render();

    fill(page, PASSWORD);
    http
      .expectOne(CONFIRM)
      .flush(
        { status: 400, errors: [{ field: 'token', message: 'El enlace no sirve' }] },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();

    expect(page.querySelector('form')).toBeNull();
    expect(page.textContent).toContain(INVALID_LINK);
    expect(page.querySelector('a[href="/recuperar-contrasena"]')).toBeTruthy();
  });
});
