import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { User } from '../users.models';
import { UserDetail } from './user-detail';

const URL = '/api/v1/admin/users/2';

const JAVIER: User = {
  id: 2,
  email: 'javi@correo.example',
  person: {
    id: 7,
    firstName: 'Javier',
    lastName: 'Hernández Luis',
    birthDate: '1992-01-08',
    phone: null,
    imageConsent: false,
    photoUrl: null,
  },
  roles: ['MEMBER'],
  active: true,
  invitationPending: false,
  invitationExpiresAt: null,
  deletionRequested: false,
};

describe('UserDetail', () => {
  let http: HttpTestingController;

  async function render(user: User | null = JAVIER) {
    TestBed.configureTestingModule({
      imports: [UserDetail],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '2' }) } },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(UserDetail);
    await fixture.whenStable();
    const request = http.expectOne(URL);
    if (user) {
      request.flush(user);
    } else {
      request.flush(null, { status: 404, statusText: 'Not Found' });
    }
    fixture.detectChanges();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function button(page: HTMLElement, text: string): HTMLButtonElement {
    const found = Array.from(page.querySelectorAll('button')).find((b) =>
      b.textContent?.trim().startsWith(text),
    );
    if (!found) throw new Error(`No hay botón «${text}»`);
    return found;
  }

  function checkbox(page: HTMLElement, label: string): HTMLInputElement {
    const found = Array.from(page.querySelectorAll('label')).find((l) =>
      l.textContent?.trim().startsWith(label),
    );
    return found?.querySelector('input') as HTMLInputElement;
  }

  function type(page: HTMLElement, selector: string, value: string) {
    const input = page.querySelector(selector) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  afterEach(() => http?.verify());

  it('muestra la persona, el email y los roles, con el de tutor sin poder tocarlo', async () => {
    const { page } = await render({ ...JAVIER, roles: ['MEMBER', 'GUARDIAN'] });

    expect(page.querySelector('h1')?.textContent).toContain('Javier Hernández Luis');
    expect(page.querySelector('.breadcrumb')?.textContent).toContain('Usuarios');
    expect((page.querySelector('#user-person') as HTMLInputElement).value).toMatch(
      /^Javier Hernández Luis · \d+ años$/,
    );
    expect((page.querySelector('#user-email') as HTMLInputElement).value).toBe(
      'javi@correo.example',
    );
    expect(checkbox(page, 'Socio').checked).toBe(true);
    expect(checkbox(page, 'Entrenador').checked).toBe(false);
    const guardian = checkbox(page, 'Tutor');
    expect(guardian.checked).toBe(true);
    expect(guardian.disabled).toBe(true);
    expect(page.textContent).not.toContain('Reenviar invitación');
    expect(page.textContent).toContain('Activa');
  });

  it('guarda los roles sin tocar el email si no cambió', async () => {
    const { fixture, page } = await render();

    checkbox(page, 'Entrenador').click();
    button(page, 'Guardar').click();
    const request = http.expectOne(`${URL}/roles`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ roles: ['MEMBER', 'COACH'] });
    request.flush({ ...JAVIER, roles: ['MEMBER', 'COACH'] });
    fixture.detectChanges();

    expect(page.textContent).toContain('Cambios guardados');
    expect(checkbox(page, 'Entrenador').checked).toBe(true);
  });

  it('muestra junto al campo el email repetido y no cambia los roles', async () => {
    const { fixture, page } = await render();

    type(page, '#user-email', 'Marta.Lopez@correo.example');
    checkbox(page, 'Entrenador').click();
    button(page, 'Guardar').click();
    const request = http.expectOne(URL);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ email: 'marta.lopez@correo.example' });
    request.flush(
      {
        detail: 'Conflicto',
        errors: [{ field: 'email', message: 'Este email ya lo usa otra cuenta' }],
      },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(page.querySelector('#user-email-error')?.textContent).toContain(
      'Este email ya lo usa otra cuenta',
    );
  });

  it('pide confirmación para desactivar y enseña el error del último administrador', async () => {
    const { fixture, page } = await render({ ...JAVIER, roles: ['ADMIN'] });

    button(page, 'Desactivar cuenta').click();
    fixture.detectChanges();
    expect(page.textContent).toContain('¿Desactivar la cuenta de javi@correo.example?');

    button(page, 'Sí, desactivar').click();
    const request = http.expectOne(URL);
    expect(request.request.body).toEqual({ active: false });
    request.flush(
      {
        detail: 'Conflicto',
        errors: [{ field: 'active', message: 'No puedes desactivar al último administrador' }],
      },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain(
      'No puedes desactivar al último administrador',
    );
    expect(page.textContent).toContain('Desactivar cuenta');
  });

  it('desactiva y vuelve a activar la cuenta', async () => {
    const { fixture, page } = await render();

    button(page, 'Desactivar cuenta').click();
    fixture.detectChanges();
    button(page, 'Sí, desactivar').click();
    http.expectOne(URL).flush({ ...JAVIER, active: false });
    fixture.detectChanges();
    expect(page.textContent).toContain('Sus sesiones se han cerrado');
    expect(page.textContent).toContain('Desactivada');

    button(page, 'Activar cuenta').click();
    const request = http.expectOne(URL);
    expect(request.request.body).toEqual({ active: true });
    request.flush(JAVIER);
    fixture.detectChanges();
    expect(page.textContent).toContain('Cuenta activada.');
  });

  it('reenvía la invitación pendiente', async () => {
    const pending: User = {
      ...JAVIER,
      invitationPending: true,
      invitationExpiresAt: '2026-12-14T12:00:00Z',
    };
    const { fixture, page } = await render(pending);
    expect(page.textContent).toContain('Invitación pendiente');
    expect(page.textContent).toContain('Caduca el 14 dic 2026');

    button(page, 'Reenviar invitación').click();
    http.expectOne(`${URL}/invitation`).flush(null);
    http.expectOne(URL).flush({ ...pending, invitationExpiresAt: '2026-12-15T12:00:00Z' });
    fixture.detectChanges();

    expect(page.textContent).toContain('Invitación reenviada a javi@correo.example.');
    expect(page.textContent).toContain('Caduca el 15 dic 2026');
  });

  it('avisa si la cuenta no existe', async () => {
    const { page } = await render(null);
    expect(page.textContent).toContain('Esta cuenta no existe.');
  });
});
