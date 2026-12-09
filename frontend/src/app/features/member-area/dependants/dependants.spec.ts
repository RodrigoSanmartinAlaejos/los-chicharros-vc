import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Dependants } from './dependants';
import { NEREA } from './dependants.testing';

describe('Dependants', () => {
  let http: HttpTestingController;

  async function render() {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Dependants);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  afterEach(() => http.verify());

  it('lista mis menores con sus equipos y el enlace a su ficha', async () => {
    const { fixture, page } = await render();
    const atteneri = {
      ...NEREA,
      id: 86,
      firstName: 'Atteneri',
      lastName: 'García Díaz',
      teams: [],
    };
    http.expectOne('/api/v1/me/dependants').flush([atteneri, NEREA]);
    await fixture.whenStable();

    const rows = page.querySelectorAll('.minor');
    expect(rows).toHaveLength(2);
    expect(rows[1].querySelector('.minor__avatar')?.textContent?.trim()).toBe('NG');
    expect(rows[1].querySelector('.meta')?.textContent?.trim()).toBe(
      'Infantil femenina · dorsal 1',
    );
    expect(rows[0].querySelector('.meta')?.textContent?.trim()).toBe('Eres su padre');
    expect(rows[1].querySelector('a')?.getAttribute('href')).toBe('/mi-area/menores/36');
  });

  it('explica la sección a quien no es tutor', async () => {
    const { fixture, page } = await render();
    http
      .expectOne('/api/v1/me/dependants')
      .flush({ status: 403 }, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();

    expect(page.textContent).toContain('Esta sección es para madres, padres y tutores legales');
  });
});
