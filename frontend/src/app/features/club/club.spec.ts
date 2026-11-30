import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Venue } from '../configuration/configuration.models';
import { ClubHistory } from './club-history/club-history';
import { ClubJoin } from './club-join/club-join';
import { ClubShell } from './club-shell/club-shell';
import { ClubVenues } from './club-venues/club-venues';
import { CLUB_INFO } from './club-info';

const VENUES: Venue[] = [
  {
    id: 1,
    name: 'Pabellón del Puerto',
    address: 'Avenida Marítima, 12, Santa Cruz de Tenerife',
    latitude: null,
    longitude: null,
  },
  {
    id: 2,
    name: 'Polideportivo La Marina',
    address: 'Calle La Marina, 3, Santa Cruz de Tenerife',
    latitude: null,
    longitude: null,
  },
];

describe('Páginas del club', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          {
            path: 'club',
            component: ClubShell,
            children: [
              { path: '', component: ClubHistory },
              { path: 'instalaciones', component: ClubVenues },
              { path: 'apuntate', component: ClubJoin },
            ],
          },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => http.verify());

  function page(): HTMLElement {
    return harness.routeNativeElement as HTMLElement;
  }

  function activeTab(): string | undefined {
    return page().querySelector('[aria-current=page]')?.textContent?.trim();
  }

  it('enseña la historia, el escudo y las redes en «El club»', async () => {
    await harness.navigateByUrl('/club');

    expect(activeTab()).toBe('El club');
    expect(page().querySelector('h1')?.textContent).toContain('Los Chicharros V.C.');
    expect(page().textContent).toContain('1998');
    expect(page().querySelector('img')?.getAttribute('src')).toBe('/escudo.svg');
    const social = Array.from(page().querySelectorAll('.social a'), (a) => a.getAttribute('href'));
    expect(social).toEqual(CLUB_INFO.social.map((n) => n.url));
  });

  it('enseña los pabellones con su dirección en «Instalaciones»', async () => {
    await harness.navigateByUrl('/club/instalaciones');
    expect(activeTab()).toBe('Instalaciones');
    expect(page().querySelector('[role=status]')?.textContent).toContain('Cargando');

    http.expectOne('/api/v1/venues').flush(VENUES);
    await harness.fixture.whenStable();

    const venues = Array.from(page().querySelectorAll('.venue'), (li) => [
      li.querySelector('h2')?.textContent,
      li.querySelector('address')?.textContent,
    ]);
    expect(venues).toEqual([
      ['Pabellón del Puerto', 'Avenida Marítima, 12, Santa Cruz de Tenerife'],
      ['Polideportivo La Marina', 'Calle La Marina, 3, Santa Cruz de Tenerife'],
    ]);
  });

  it('avisa si no puede cargar las instalaciones', async () => {
    await harness.navigateByUrl('/club/instalaciones');
    http.expectOne('/api/v1/venues').flush(null, { status: 503, statusText: 'Unavailable' });
    await harness.fixture.whenStable();

    expect(page().querySelector('[role=alert]')?.textContent).toContain(
      'No se han podido cargar las instalaciones',
    );
  });

  it('dice que no hay instalaciones si la lista está vacía', async () => {
    await harness.navigateByUrl('/club/instalaciones');
    http.expectOne('/api/v1/venues').flush([]);
    await harness.fixture.whenStable();

    expect(page().textContent).toContain('Todavía no hay instalaciones publicadas.');
  });

  it('enseña las categorías y el correo de contacto en «Apúntate»', async () => {
    await harness.navigateByUrl('/club/apuntate');

    expect(activeTab()).toBe('Apúntate');
    const rows = Array.from(page().querySelectorAll('tbody tr'), (tr) => [
      tr.querySelector('th')?.textContent,
      tr.querySelector('td')?.textContent,
    ]);
    expect(rows).toEqual([
      ['Alevín', '2015 y 2016'],
      ['Infantil', '2013 y 2014'],
      ['Cadete', '2011 y 2012'],
      ['Juvenil', '2009 y 2010'],
      ['Sénior', '2008 y anteriores'],
    ]);
    const mail = page().querySelector('a[href^="mailto:"]');
    expect(mail?.getAttribute('href')).toBe(`mailto:${CLUB_INFO.email}`);
  });
});
