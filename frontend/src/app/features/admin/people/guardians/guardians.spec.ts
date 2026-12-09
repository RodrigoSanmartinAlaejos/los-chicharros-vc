import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Page } from '../../../../shared/page';
import { Guardianship, Person } from '../people.models';
import { Guardians } from './guardians';

const URL = '/api/v1/people';
const NEREA: Person = {
  id: 36,
  firstName: 'Nerea',
  lastName: 'García Delgado',
  birthDate: '2014-11-09',
  phone: null,
  imageConsent: true,
  photoUrl: null,
};
const EDUARDO: Person = {
  id: 97,
  firstName: 'Eduardo',
  lastName: 'García Linares',
  birthDate: '1990-11-21',
  phone: '612 345 678',
  imageConsent: false,
  photoUrl: null,
};
const ROSA: Person = { ...EDUARDO, id: 98, firstName: 'Rosa', lastName: 'Delgado Mesa' };
const FATHER: Guardianship = { id: 5, guardian: EDUARDO, relationship: 'FATHER', hasAccount: true };

function pageOf(content: Person[]): Page<Person> {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: 1 };
}

describe('Guardians', () => {
  let http: HttpTestingController;

  async function render(guardians: Guardianship[]) {
    TestBed.configureTestingModule({
      imports: [Guardians],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Guardians);
    fixture.componentRef.setInput('minor', NEREA);
    await fixture.whenStable();
    http.expectOne(`${URL}/36/guardians`).flush(guardians);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  function button(page: HTMLElement, text: string): HTMLButtonElement {
    const found = Array.from(page.querySelectorAll('button')).find(
      (b) => b.textContent?.replace(/\s+/g, ' ').trim() === text,
    );
    if (!found) throw new Error(`No hay botón «${text}»`);
    return found;
  }

  async function search(
    fixture: { whenStable(): Promise<unknown> },
    page: HTMLElement,
    text: string,
  ) {
    const input = page.querySelector('#guardian-search') as HTMLInputElement;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    await new Promise((resolve) => setTimeout(resolve, 350));
    await fixture.whenStable();
  }

  function choose(page: HTMLElement, relationship: string) {
    const select = page.querySelector('#guardian-relationship') as HTMLSelectElement;
    select.value = relationship;
    select.dispatchEvent(new Event('change'));
  }

  afterEach(() => http.verify());

  it('lista los tutores con su relación y si tienen cuenta', async () => {
    const mother: Guardianship = {
      id: 6,
      guardian: ROSA,
      relationship: 'MOTHER',
      hasAccount: false,
    };
    const { page } = await render([FATHER, mother]);

    const items = page.querySelectorAll('.guardians__item');
    expect(items).toHaveLength(2);
    expect(items[0].textContent).toContain('García Linares, Eduardo');
    expect(items[0].textContent).toContain('Padre');
    expect(items[0].textContent).toContain('Con cuenta');
    expect(items[1].textContent).toContain('Madre');
    expect(items[1].textContent).toContain('Sin cuenta');
    expect(page.textContent).toContain('Madre, padre o tutor legal de Nerea García Delgado');
  });

  it('dice que aún no tiene tutores', async () => {
    const { page } = await render([]);

    expect(page.textContent).toContain('Todavía no tiene tutores');
    expect(button(page, 'Añadir tutor').disabled).toBe(true);
  });

  it('busca solo adultos con fecha de nacimiento y añade el elegido', async () => {
    const { fixture, page } = await render([]);
    const undated = { ...ROSA, id: 99, birthDate: null };
    const child = { ...NEREA, id: 40, firstName: 'Atteneri' };

    await search(fixture, page, ' garcía ');
    const query = http.expectOne((r) => r.url === URL && r.params.get('search') === 'garcía');
    query.flush(pageOf([NEREA, child, undated, EDUARDO]));
    await fixture.whenStable();

    // Ni el propio menor, ni otro menor, ni alguien sin fecha
    const candidates = page.querySelectorAll('.guardians__candidate');
    expect(candidates).toHaveLength(1);
    expect(candidates[0].textContent).toContain('García Linares, Eduardo');
    (candidates[0] as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(page.querySelector('.guardians__chosen')?.textContent).toContain(
      'Eduardo García Linares',
    );

    choose(page, 'FATHER');
    button(page, 'Añadir tutor').click();
    const add = http.expectOne({ method: 'POST', url: `${URL}/36/guardians` });
    expect(add.request.body).toEqual({ guardianId: 97, relationship: 'FATHER' });
    add.flush(FATHER);
    http.expectOne(`${URL}/36/guardians`).flush([FATHER]);
    await fixture.whenStable();

    expect(page.querySelectorAll('.guardians__item')).toHaveLength(1);
    expect(page.querySelector('.guardians__chosen')).toBeNull();
    expect(page.querySelector('[aria-live]')?.textContent).toContain(
      'Se ha añadido a Eduardo García Linares entre los tutores de Nerea García Delgado',
    );
  });

  it('no repite en la búsqueda a quien ya es tutor', async () => {
    const { fixture, page } = await render([FATHER]);

    await search(fixture, page, 'garcía');
    http.expectOne((r) => r.url === URL).flush(pageOf([EDUARDO]));
    await fixture.whenStable();

    expect(page.textContent).toContain('Ningún adulto coincide con «garcía»');
  });

  it('enseña el error de la API junto al tutor elegido', async () => {
    const { fixture, page } = await render([]);
    await search(fixture, page, 'rosa');
    http.expectOne((r) => r.url === URL).flush(pageOf([ROSA]));
    await fixture.whenStable();
    (page.querySelector('.guardians__candidate') as HTMLButtonElement).click();
    await fixture.whenStable();

    choose(page, 'MOTHER');
    button(page, 'Añadir tutor').click();
    http.expectOne({ method: 'POST', url: `${URL}/36/guardians` }).flush(
      {
        status: 409,
        detail: 'Conflicto',
        errors: [
          {
            field: 'guardianId',
            message: 'Rosa Delgado Mesa ya está entre los tutores de Nerea García Delgado',
          },
        ],
      },
      { status: 409, statusText: 'Conflict' },
    );
    await fixture.whenStable();

    expect(page.querySelector('.guardians__chosen + .field__error')?.textContent).toContain(
      'ya está entre los tutores',
    );
  });

  it('pide elegir la relación', async () => {
    const { fixture, page } = await render([]);
    await search(fixture, page, 'rosa');
    http.expectOne((r) => r.url === URL).flush(pageOf([ROSA]));
    await fixture.whenStable();
    (page.querySelector('.guardians__candidate') as HTMLButtonElement).click();
    await fixture.whenStable();

    button(page, 'Añadir tutor').click();
    await fixture.whenStable();

    expect(page.querySelector('#guardian-relationship-error')?.textContent).not.toBe('');
  });

  it('quita un tutor tras confirmarlo', async () => {
    const { fixture, page } = await render([FATHER]);

    button(page, 'Quitar a Eduardo García Linares').click();
    await fixture.whenStable();
    expect(page.querySelector('.confirm')?.textContent).toContain(
      '¿Quitar a Eduardo García Linares?',
    );
    button(page, 'Sí, quitar').click();

    http.expectOne({ method: 'DELETE', url: `${URL}/36/guardians/5` }).flush(null);
    http.expectOne(`${URL}/36/guardians`).flush([]);
    await fixture.whenStable();

    expect(page.textContent).toContain('Todavía no tiene tutores');
  });
});
