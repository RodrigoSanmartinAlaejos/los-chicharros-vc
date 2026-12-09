import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { NEREA } from '../dependants.testing';
import { DependantDetail } from './dependant-detail';

describe('DependantDetail', () => {
  let http: HttpTestingController;

  async function render(id: number) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'mi-area/menores/:id', component: DependantDetail }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    const navigation = harness.navigateByUrl(`/mi-area/menores/${id}`);
    await new Promise((resolve) => setTimeout(resolve));
    http.expectOne('/api/v1/me/dependants').flush([NEREA]);
    await navigation;
    harness.detectChanges();
    await harness.fixture.whenStable();
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  function type(page: HTMLElement, selector: string, value: string) {
    const input = page.querySelector(selector) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  afterEach(() => http.verify());

  it('enseña su edad, qué soy, sus equipos y sus datos', async () => {
    const { page } = await render(36);

    expect(page.querySelector('h1')?.textContent).toBe('Nerea García Delgado');
    expect(page.querySelector('.subtitle')?.textContent).toMatch(/^\d+ años · Eres su padre$/);
    expect(page.querySelector('.team__name')?.textContent).toBe('Infantil femenina');
    expect(page.querySelector('.team__shirt')?.textContent).toContain('1');
    expect(page.querySelector('.team .meta')?.textContent).toBe('Colocador · entrena Marta L.');
    expect((page.querySelector('#minor-phone') as HTMLInputElement).value).toBe('612 345 678');
    expect((page.querySelector('#minor-consent') as HTMLInputElement).checked).toBe(true);
  });

  it('retira el consentimiento y guarda el teléfono', async () => {
    const { harness, page } = await render(36);

    (page.querySelector('#minor-consent') as HTMLInputElement).click();
    type(page, '#minor-phone', ' 622 111 222 ');
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const update = http.expectOne({ method: 'PUT', url: '/api/v1/me/dependants/36' });
    expect(update.request.body).toEqual({ phone: '622 111 222', imageConsent: false });
    update.flush({ ...NEREA, phone: '622 111 222', imageConsent: false });
    await harness.fixture.whenStable();

    expect(page.querySelector('.alert--success')?.textContent).toBe('Cambios guardados.');
    expect((page.querySelector('#minor-consent') as HTMLInputElement).checked).toBe(false);
  });

  it('no deja guardar un teléfono mal escrito', async () => {
    const { harness, page } = await render(36);

    type(page, '#minor-phone', '612-345');
    (page.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await harness.fixture.whenStable();

    expect(page.querySelector('#minor-phone-error')?.textContent).toContain('612 345 678');
  });

  it('dice que no lo encuentra si no es uno de mis menores', async () => {
    const { page } = await render(99);

    expect(page.querySelector('h1')?.textContent).toBe('Menor no encontrado');
    expect(page.querySelector('form')).toBeNull();
  });
});
