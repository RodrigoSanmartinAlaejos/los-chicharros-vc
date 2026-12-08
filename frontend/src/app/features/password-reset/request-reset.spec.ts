import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RequestReset, SENT } from './request-reset';

const URL = '/api/v1/auth/password-reset';

describe('RequestReset', () => {
  let http: HttpTestingController;

  async function render() {
    TestBed.configureTestingModule({
      imports: [RequestReset],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(RequestReset);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function send(page: HTMLElement, email: string) {
    const input = page.querySelector('#reset-email') as HTMLInputElement;
    input.value = email;
    input.dispatchEvent(new Event('input'));
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
  }

  afterEach(() => http?.verify());

  it('envía el email y enseña siempre el mismo mensaje', async () => {
    const { fixture, page } = await render();

    send(page, ' ana@correo.example ');
    const request = http.expectOne(URL);
    expect(request.request.body).toEqual({ email: 'ana@correo.example' });
    request.flush(null, { status: 202, statusText: 'Accepted' });
    fixture.detectChanges();

    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('[role="status"]')?.textContent).toContain(SENT);
  });

  it('pide un email válido antes de enviar', async () => {
    const { fixture, page } = await render();

    send(page, 'no-es-un-email');
    fixture.detectChanges();

    expect(page.querySelector('#reset-email-error')?.textContent).toContain('email válido');
    http.expectNone(URL);
  });
});
