import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DeletionRequest } from '../users.models';
import { DeletionRequests } from './deletion-requests';

const URL = '/api/v1/admin/deletion-requests';
const DAY = 24 * 60 * 60 * 1000;

function request(
  id: number,
  fullName: string | null,
  days: number,
  completedAt: string | null = null,
): DeletionRequest {
  const requestedAt = new Date(Date.now() - days * DAY - 60_000);
  return {
    id,
    user: { id: 10 + id, email: `cuenta${id}@correo.example`, fullName },
    requestedAt: requestedAt.toISOString(),
    dueAt: new Date(requestedAt.getTime() + 30 * DAY).toISOString(),
    completedAt,
  };
}

describe('DeletionRequests', () => {
  let http: HttpTestingController;

  async function render(requests: DeletionRequest[]) {
    TestBed.configureTestingModule({
      imports: [DeletionRequests],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(DeletionRequests);
    await fixture.whenStable();
    http.expectOne((r) => r.url === URL && r.params.get('status') === 'pending').flush(requests);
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

  afterEach(() => http?.verify());

  it('lista las pendientes con los días que llevan y destaca las que pasan de 25', async () => {
    const { page } = await render([request(1, 'Pablo Suárez Díaz', 27), request(2, null, 4)]);

    const rows = page.querySelectorAll('tbody tr');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Pablo Suárez Díaz');
    expect(rows[0].textContent).toContain('cuenta1@correo.example');
    expect(rows[0].textContent).toContain('27 de 30 días');
    expect(rows[0].classList).toContain('late');
    expect(rows[1].textContent).toContain('cuenta2@correo.example');
    expect(rows[1].classList).not.toContain('late');
  });

  it('pide confirmación y atiende la petición', async () => {
    const { fixture, page } = await render([request(1, 'Pablo Suárez Díaz', 27)]);

    button(page, 'Atender').click();
    fixture.detectChanges();
    expect(page.textContent).toContain('No se puede deshacer');
    button(page, 'Cancelar').click();
    fixture.detectChanges();
    expect(page.textContent).not.toContain('No se puede deshacer');

    button(page, 'Atender').click();
    fixture.detectChanges();
    button(page, 'Sí, borrar sus datos').click();
    http
      .expectOne(`${URL}/1/complete`)
      .flush({ ...request(1, 'Persona eliminada', 27), completedAt: new Date().toISOString() });
    http.expectOne((r) => r.url === URL && r.params.get('status') === 'pending').flush([]);
    fixture.detectChanges();

    expect(page.querySelector('[role="status"]')?.textContent).toContain(
      'Petición de Pablo Suárez Díaz atendida',
    );
    expect(page.textContent).toContain('No hay peticiones pendientes.');
  });

  it('muestra el motivo si la API no deja atenderla', async () => {
    const { fixture, page } = await render([request(1, null, 3)]);

    button(page, 'Atender').click();
    fixture.detectChanges();
    button(page, 'Sí, borrar sus datos').click();
    http
      .expectOne(`${URL}/1/complete`)
      .flush(
        { detail: 'Es la cuenta del único administrador activo: da antes el rol a otra cuenta' },
        { status: 409, statusText: 'Conflict' },
      );
    fixture.detectChanges();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain(
      'único administrador activo',
    );
  });

  it('con «Todas» enseña también las atendidas', async () => {
    const { fixture, page } = await render([]);
    expect(page.textContent).toContain('No hay peticiones pendientes.');

    button(page, 'Todas').click();
    http
      .expectOne((r) => r.url === URL && r.params.get('status') === 'all')
      .flush([request(3, 'Persona eliminada', 40, '2026-12-01T10:00:00Z')]);
    fixture.detectChanges();

    const row = page.querySelector('tbody tr') as HTMLElement;
    expect(row.textContent).toContain('Atendida el 1 dic 2026');
    expect(row.querySelector('button')).toBeNull();
  });
});
