import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Page } from '../../../shared/page';
import { Person } from '../people/people.models';
import { Users, ageOn } from './users';
import { DeletionRequest, User } from './users.models';

const URL = '/api/v1/admin/users';
const PEOPLE = '/api/v1/people';
const DELETIONS = '/api/v1/admin/deletion-requests';
const DAY = 24 * 60 * 60 * 1000;

/** Petición pedida hace `days` días. */
function deletion(id: number, fullName: string | null, days: number): DeletionRequest {
  const requestedAt = new Date(Date.now() - days * DAY - 60_000);
  return {
    id,
    user: { id: 10 + id, email: `cuenta${id}@correo.example`, fullName },
    requestedAt: requestedAt.toISOString(),
    dueAt: new Date(requestedAt.getTime() + 30 * DAY).toISOString(),
    completedAt: null,
  };
}

const JAVIER: Person = {
  id: 7,
  firstName: 'Javier',
  lastName: 'Hernández Luis',
  birthDate: '1992-01-08',
  phone: null,
  imageConsent: false,
  photoUrl: null,
};
const LUCIA: Person = {
  id: 8,
  firstName: 'Lucía',
  lastName: 'Marrero Cabrera',
  birthDate: `${new Date().getFullYear() - 15}-03-14`,
  phone: null,
  imageConsent: true,
  photoUrl: null,
};
const ADMIN: User = {
  id: 1,
  email: 'admin@loschicharros.test',
  person: null,
  roles: ['ADMIN'],
  active: true,
  invitationPending: false,
  invitationExpiresAt: null,
  deletionRequested: false,
};
const PENDING: User = {
  id: 2,
  email: 'javi@correo.example',
  person: JAVIER,
  roles: ['MEMBER', 'COACH'],
  active: true,
  invitationPending: true,
  invitationExpiresAt: '2026-12-14T12:00:00Z',
  deletionRequested: false,
};

function pageOf<T>(content: T[]): Page<T> {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: 1 };
}

describe('Users', () => {
  let http: HttpTestingController;

  async function render(deletions: DeletionRequest[] = []) {
    TestBed.configureTestingModule({
      imports: [Users],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Users);
    await fixture.whenStable();
    http
      .expectOne((r) => r.url === DELETIONS && r.params.get('status') === 'pending')
      .flush(deletions);
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function expectList() {
    return http.expectOne(
      (r) => r.method === 'GET' && r.url === URL && r.params.get('page') === '0',
    );
  }

  function button(page: HTMLElement, text: string): HTMLButtonElement {
    const found = Array.from(page.querySelectorAll('button')).find((b) =>
      b.textContent?.trim().startsWith(text),
    );
    if (!found) throw new Error(`No hay botón «${text}»`);
    return found;
  }

  function type(page: HTMLElement, selector: string, value: string) {
    const input = page.querySelector(selector) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  /** Abre el alta, busca «Javi» y elige a Javier. */
  async function chooseJavier(
    fixture: { whenStable(): Promise<unknown>; detectChanges(): void },
    page: HTMLElement,
  ) {
    button(page, '+ Nueva cuenta').click();
    fixture.detectChanges();
    type(page, '#user-person', 'Javi');
    await new Promise((resolve) => setTimeout(resolve, 350));
    http
      .expectOne((r) => r.url === PEOPLE && r.params.get('search') === 'Javi')
      .flush(pageOf([JAVIER, LUCIA]));
    fixture.detectChanges();
  }

  afterEach(() => http?.verify());

  it('calcula la edad cumplida', () => {
    expect(ageOn('2008-12-08', new Date(2026, 11, 7))).toBe(17);
    expect(ageOn('2008-12-07', new Date(2026, 11, 7))).toBe(18);
  });

  it('lista las cuentas con sus roles y su estado', async () => {
    const { fixture, page } = await render();
    expect(page.textContent).toContain('Cargando cuentas');

    expectList().flush(pageOf([ADMIN, PENDING]));
    fixture.detectChanges();

    const rows = page.querySelectorAll('tbody tr');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Administrador');
    expect(rows[0].textContent).toContain('Activa');
    expect(rows[0].textContent).not.toContain('Reenviar');
    expect(rows[1].textContent).toContain('Javier Hernández Luis');
    expect(rows[1].textContent).toContain('Socio');
    expect(rows[1].textContent).toContain('Entrenador');
    expect(rows[1].textContent).toContain('Invitación pendiente');
    expect(rows[1].textContent).toContain('caduca el 14 dic 2026');
  });

  it('enlaza cada nombre con la ficha de la cuenta', async () => {
    const { fixture, page } = await render();
    expectList().flush(pageOf([PENDING]));
    fixture.detectChanges();

    const link = page.querySelector('tbody a') as HTMLAnchorElement;
    expect(link.getAttribute('href')).toBe('/gestion/usuarios/2');
    expect(link.textContent).toContain('Javier Hernández Luis');
  });

  it('busca por nombre o email y filtra por rol', async () => {
    const { fixture, page } = await render();
    expectList().flush(pageOf([ADMIN, PENDING]));
    fixture.detectChanges();

    // Espera 300 ms antes de buscar
    type(page, '#users-search', '  javi ');
    await new Promise((resolve) => setTimeout(resolve, 350));
    http
      .expectOne((r) => r.url === URL && r.params.get('search') === 'javi' && !r.params.has('role'))
      .flush(pageOf([PENDING]));
    fixture.detectChanges();
    expect(page.querySelectorAll('tbody tr').length).toBe(1);
    expect(page.textContent).toContain('1 cuenta');

    // El rol se suma a la búsqueda y vuelve a la primera página
    const select = page.querySelector('#users-role') as HTMLSelectElement;
    select.value = select.options[3].value;
    select.dispatchEvent(new Event('change'));
    http
      .expectOne(
        (r) =>
          r.url === URL &&
          r.params.get('search') === 'javi' &&
          r.params.get('role') === 'COACH' &&
          r.params.get('page') === '0',
      )
      .flush(pageOf([]));
    fixture.detectChanges();
    expect(page.textContent).toContain('Ninguna cuenta coincide con la búsqueda.');
  });

  it('reenvía la invitación y lo avisa', async () => {
    const { fixture, page } = await render();
    expectList().flush(pageOf([PENDING]));
    fixture.detectChanges();

    button(page, 'Reenviar invitación').click();
    const resend = http.expectOne(`${URL}/2/invitation`);
    expect(resend.request.method).toBe('POST');
    resend.flush(null, { status: 204, statusText: 'No Content' });
    expectList().flush(pageOf([PENDING]));
    fixture.detectChanges();

    expect(page.querySelector('[role="status"]')?.textContent).toContain(
      'Invitación reenviada a javi@correo.example',
    );
  });

  it('crea la cuenta de un adulto con sus roles y no deja elegir menores', async () => {
    const { fixture, page } = await render();
    expectList().flush(pageOf([ADMIN]));
    fixture.detectChanges();
    await chooseJavier(fixture, page);

    const candidates = page.querySelector('.candidates') as HTMLElement;
    expect(candidates.textContent).toContain('Lucía Marrero Cabrera · 15 años (menor: sin cuenta)');
    expect(Array.from(candidates.querySelectorAll('button')).length).toBe(1);

    button(page, 'Javier Hernández Luis').click();
    fixture.detectChanges();
    type(page, '#user-email', ' javi@correo.example ');
    const checks = page.querySelectorAll<HTMLInputElement>('.roles input[type="checkbox"]');
    // Socio y Entrenador; el último (Tutor) está desactivado
    checks[0].click();
    checks[1].click();
    expect(checks[checks.length - 1].disabled).toBe(true);
    fixture.detectChanges();

    button(page, 'Crear e invitar').click();
    const create = http.expectOne((r) => r.method === 'POST' && r.url === URL);
    expect(create.request.body).toEqual({
      personId: 7,
      email: 'javi@correo.example',
      roles: ['MEMBER', 'COACH'],
    });
    create.flush(PENDING);
    expectList().flush(pageOf([ADMIN, PENDING]));
    fixture.detectChanges();

    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('[role="status"]')?.textContent).toContain(
      'Invitación enviada a javi@correo.example',
    );
  });

  it('pide un rol y muestra junto al campo el email repetido', async () => {
    const { fixture, page } = await render();
    expectList().flush(pageOf([]));
    fixture.detectChanges();
    await chooseJavier(fixture, page);
    button(page, 'Javier Hernández Luis').click();
    fixture.detectChanges();
    type(page, '#user-email', 'marta@correo.example');

    button(page, 'Crear e invitar').click();
    fixture.detectChanges();
    expect(page.querySelector('#user-roles-error')?.textContent).toContain('Marca al menos un rol');
    http.expectNone(URL, 'sin roles no se envía');

    page.querySelectorAll<HTMLInputElement>('.roles input[type="checkbox"]')[1].click();
    fixture.detectChanges();
    button(page, 'Crear e invitar').click();
    http
      .expectOne((r) => r.method === 'POST' && r.url === URL)
      .flush(
        {
          status: 409,
          detail: 'Este email ya lo usa otra cuenta',
          errors: [{ field: 'email', message: 'Este email ya lo usa otra cuenta' }],
        },
        { status: 409, statusText: 'Conflict' },
      );
    fixture.detectChanges();

    expect(page.querySelector('#user-email-error')?.textContent).toContain(
      'Este email ya lo usa otra cuenta',
    );
    expect(page.querySelector('#user-email')?.getAttribute('aria-invalid')).toBe('true');
  });

  describe('peticiones de borrado (H37)', () => {
    it('no avisa si no hay ninguna pendiente', async () => {
      const { fixture, page } = await render();
      expectList().flush(pageOf([ADMIN]));
      fixture.detectChanges();

      expect(page.querySelector('.deletions')).toBeNull();
    });

    it('avisa de las pendientes con la que más lleva y enlaza a la lista', async () => {
      const { fixture, page } = await render([
        deletion(1, 'Pablo Suárez Díaz', 12),
        deletion(2, null, 3),
      ]);
      expectList().flush(pageOf([ADMIN, { ...PENDING, deletionRequested: true }]));
      fixture.detectChanges();

      const banner = page.querySelector('.deletions') as HTMLElement;
      expect(banner.textContent).toContain('2 peticiones de borrado');
      expect(banner.textContent).toContain('la de Pablo Suárez Díaz lleva 12 días (plazo: 30)');
      expect(banner.classList).not.toContain('deletions--late');
      expect(banner.querySelector('a')?.getAttribute('href')).toBe('/gestion/usuarios/peticiones');
      expect(page.querySelectorAll('tbody tr')[1].textContent).toContain('Pidió el borrado');
    });

    it('la destaca cuando pasa de 25 días', async () => {
      const { fixture, page } = await render([deletion(1, null, 27)]);
      expectList().flush(pageOf([ADMIN]));
      fixture.detectChanges();

      const banner = page.querySelector('.deletions') as HTMLElement;
      expect(banner.textContent).toContain('1 petición de borrado');
      expect(banner.textContent).toContain('la de cuenta1@correo.example lleva 27 días');
      expect(banner.classList).toContain('deletions--late');
    });
  });
});
