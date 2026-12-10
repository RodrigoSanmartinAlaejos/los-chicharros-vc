import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Me } from '../me.api';
import { Profile } from './profile';

const URL = '/api/v1/me';

const PERSON = {
  id: 9,
  firstName: 'Ana',
  lastName: 'Martín Rodríguez',
  birthDate: '1990-05-02',
  phone: '612 345 678' as string | null,
  imageConsent: false,
  photoUrl: null,
};
const ANA: Me = {
  id: 3,
  email: 'ana.martin@correo.example',
  roles: ['MEMBER'],
  person: PERSON,
  deletionRequestedAt: null,
};

describe('Profile', () => {
  let http: HttpTestingController;

  async function render(me: Me = ANA) {
    TestBed.configureTestingModule({
      imports: [Profile],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Profile);
    await fixture.whenStable();
    http.expectOne(URL).flush(me);
    fixture.detectChanges();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function type(page: HTMLElement, selector: string, value: string) {
    const input = page.querySelector(selector) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function submit(page: HTMLElement, index: number) {
    page.querySelectorAll('form')[index].dispatchEvent(new Event('submit'));
  }

  afterEach(() => http?.verify());

  it('muestra el nombre y el email sin poder cambiarlos, y el teléfono', async () => {
    const { page } = await render();

    const name = page.querySelector('#profile-name') as HTMLInputElement;
    const email = page.querySelector('#profile-email') as HTMLInputElement;
    expect(name.value).toBe('Ana Martín Rodríguez');
    expect(name.readOnly).toBe(true);
    expect(email.value).toBe('ana.martin@correo.example');
    expect(email.readOnly).toBe(true);
    expect(page.textContent).toContain('Para cambiarlo, pídeselo al club.');
    expect((page.querySelector('#profile-phone') as HTMLInputElement).value).toBe('612 345 678');
  });

  it('guarda el teléfono y el consentimiento', async () => {
    const { fixture, page } = await render();

    type(page, '#profile-phone', ' +34 600 111 222 ');
    (page.querySelector('#profile-consent') as HTMLInputElement).click();
    submit(page, 0);
    const request = http.expectOne({ method: 'PUT', url: URL });
    expect(request.request.body).toEqual({ phone: '+34 600 111 222', imageConsent: true });
    request.flush({ ...ANA, person: { ...PERSON, phone: '+34 600 111 222', imageConsent: true } });
    fixture.detectChanges();

    expect(page.textContent).toContain('Datos guardados.');
  });

  it('borra el teléfono si se deja vacío y no deja uno mal escrito', async () => {
    const { fixture, page } = await render();

    type(page, '#profile-phone', '612-34');
    submit(page, 0);
    fixture.detectChanges();
    expect(page.querySelector('#profile-phone-error')?.textContent).toContain('612 345 678');

    type(page, '#profile-phone', '');
    submit(page, 0);
    const request = http.expectOne({ method: 'PUT', url: URL });
    expect(request.request.body.phone).toBeNull();
    request.flush({ ...ANA, person: { ...PERSON, phone: null } });
  });

  it('cambia la contraseña y avisa de que se cierran las demás sesiones', async () => {
    const { fixture, page } = await render();

    type(page, '#profile-current-password', 'la-de-siempre-123');
    type(page, '#profile-new-password', 'otra-mucho-mas-larga');
    submit(page, 1);
    const request = http.expectOne({ method: 'PUT', url: `${URL}/password` });
    expect(request.request.body).toEqual({
      currentPassword: 'la-de-siempre-123',
      newPassword: 'otra-mucho-mas-larga',
    });
    request.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(page.textContent).toContain('Hemos cerrado tus sesiones en otros dispositivos.');
    expect((page.querySelector('#profile-new-password') as HTMLInputElement).value).toBe('');
  });

  it('muestra junto al campo que la contraseña actual no es correcta', async () => {
    const { fixture, page } = await render();

    type(page, '#profile-current-password', 'no-es-esta');
    type(page, '#profile-new-password', 'corta');
    submit(page, 1);
    fixture.detectChanges();
    expect(page.querySelector('#profile-new-password-error')?.textContent).toContain(
      '12 caracteres o más',
    );

    type(page, '#profile-new-password', 'otra-mucho-mas-larga');
    submit(page, 1);
    http.expectOne(`${URL}/password`).flush(
      {
        detail: 'La petición tiene campos no válidos',
        errors: [{ field: 'currentPassword', message: 'La contraseña actual no es correcta' }],
      },
      { status: 400, statusText: 'Bad Request' },
    );
    fixture.detectChanges();

    expect(page.querySelector('#profile-current-password-error')?.textContent).toContain(
      'La contraseña actual no es correcta',
    );
    expect(page.textContent).not.toContain('Contraseña cambiada');
  });

  it('no ofrece editar datos personales a la cuenta sin persona', async () => {
    const { page } = await render({ ...ANA, person: null });

    expect(page.querySelector('#profile-phone')).toBeNull();
    expect(page.textContent).toContain('no tiene datos personales');
    expect(page.querySelector('#profile-current-password')).not.toBeNull();
  });

  describe('Mis datos personales (H36)', () => {
    afterEach(() => vi.restoreAllMocks());

    function downloadButton(page: HTMLElement): HTMLButtonElement {
      return [...page.querySelectorAll('button')].find((b) =>
        b.textContent?.includes('Descargar mis datos'),
      ) as HTMLButtonElement;
    }

    it('descarga el fichero mis-datos.json', async () => {
      const createUrl = vi
        .spyOn(globalThis.URL, 'createObjectURL')
        .mockReturnValue('blob:mis-datos');
      vi.spyOn(globalThis.URL, 'revokeObjectURL').mockImplementation(() => undefined);
      const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (
        this: HTMLAnchorElement,
      ) {
        expect(this.download).toBe('mis-datos.json');
        expect(this.href).toBe('blob:mis-datos');
      });
      const { fixture, page } = await render();

      const button = downloadButton(page);
      button.click();
      fixture.detectChanges();
      expect(button.textContent).toContain('Preparando el fichero');
      expect(button.disabled).toBe(true);

      const request = http.expectOne(`${URL}/export`);
      expect(request.request.responseType).toBe('blob');
      request.flush(new Blob(['{}'], { type: 'application/json' }));
      fixture.detectChanges();

      expect(createUrl).toHaveBeenCalledOnce();
      expect(click).toHaveBeenCalledOnce();
      expect(button.disabled).toBe(false);
      expect(page.querySelector('a[download]')).toBeNull();
    });

    it('avisa si no se ha podido descargar', async () => {
      const { fixture, page } = await render();

      downloadButton(page).click();
      http
        .expectOne(`${URL}/export`)
        .flush(new Blob(), { status: 500, statusText: 'Internal Server Error' });
      fixture.detectChanges();

      expect(page.querySelector('[role="alert"]')?.textContent).toContain(
        'No se han podido descargar tus datos',
      );
      expect(downloadButton(page).textContent).toContain('Descargar mis datos (JSON)');
    });
  });

  describe('Pedir el borrado de mis datos (H37)', () => {
    function buttonStartingWith(page: HTMLElement, text: string): HTMLButtonElement {
      return [...page.querySelectorAll('button')].find((b) =>
        b.textContent?.trim().startsWith(text),
      ) as HTMLButtonElement;
    }

    it('pide confirmación y envía la petición', async () => {
      const { fixture, page } = await render();

      buttonStartingWith(page, 'Pedir el borrado de mis datos').click();
      fixture.detectChanges();
      expect(page.textContent).toContain('no se podrá deshacer');
      buttonStartingWith(page, 'Cancelar').click();
      fixture.detectChanges();
      expect(page.textContent).not.toContain('no se podrá deshacer');

      buttonStartingWith(page, 'Pedir el borrado de mis datos').click();
      fixture.detectChanges();
      buttonStartingWith(page, 'Sí, pedir el borrado').click();
      const request = http.expectOne(`${URL}/deletion-request`);
      expect(request.request.method).toBe('POST');
      request.flush({
        id: 1,
        user: { id: 3, email: ANA.email, fullName: 'Ana Martín Rodríguez' },
        requestedAt: '2026-12-10T10:00:00Z',
        dueAt: '2027-01-09T10:00:00Z',
        completedAt: null,
      });
      fixture.detectChanges();

      expect(page.querySelector('.alert--info')?.textContent).toContain(
        'Pediste el borrado de tus datos el 10 dic 2026. El club lo hará antes del 9 ene 2027.',
      );
      expect(buttonStartingWith(page, 'Pedir el borrado')).toBeUndefined();
    });

    it('recuerda la petición pendiente al volver al perfil', async () => {
      const { page } = await render({ ...ANA, deletionRequestedAt: '2026-12-10T10:00:00Z' });

      expect(page.querySelector('.alert--info')?.textContent).toContain(
        'Pediste el borrado de tus datos el 10 dic 2026',
      );
      expect(buttonStartingWith(page, 'Pedir el borrado')).toBeUndefined();
    });

    it('muestra el motivo si la API la rechaza', async () => {
      const { fixture, page } = await render();

      buttonStartingWith(page, 'Pedir el borrado de mis datos').click();
      fixture.detectChanges();
      buttonStartingWith(page, 'Sí, pedir el borrado').click();
      http
        .expectOne(`${URL}/deletion-request`)
        .flush(
          { detail: 'Ya pediste el borrado de tus datos el 10 de diciembre' },
          { status: 409, statusText: 'Conflict' },
        );
      fixture.detectChanges();

      expect(page.querySelector('[role="alert"]')?.textContent).toContain('Ya pediste el borrado');
    });
  });
});
