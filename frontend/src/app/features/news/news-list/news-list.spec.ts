import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RESPONSE_INIT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Page } from '../../../shared/page';
import { NewsSummary } from '../news.models';
import { PublicNewsList } from './news-list';

function news(id: number, type: NewsSummary['type'] = 'MATCH_REPORT'): NewsSummary {
  return {
    id,
    title: `Noticia ${id}`,
    slug: `noticia-${id}`,
    summary: `Resumen ${id}`,
    imageUrl: null,
    type,
    featured: false,
    publishedAt: '2026-11-14T10:00:00Z',
  };
}

function apiPage(content: NewsSummary[], number: number, totalElements: number): Page<NewsSummary> {
  return {
    content,
    page: number,
    size: 10,
    totalElements,
    totalPages: Math.ceil(totalElements / 10),
  };
}

const TEN = Array.from({ length: 10 }, (_, i) => news(i + 1));

describe('PublicNewsList', () => {
  let http: HttpTestingController;
  let response: { status?: number };

  async function open(url: string) {
    response = {};
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'noticias', component: PublicNewsList }]),
        { provide: RESPONSE_INIT, useValue: response },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    return { harness, page: harness.routeNativeElement as HTMLElement };
  }

  function expectList(params: Record<string, string>) {
    const request = http.expectOne((r) => r.url === '/api/v1/news');
    for (const [key, value] of Object.entries(params)) {
      expect(request.request.params.get(key)).toBe(value);
    }
    return request;
  }

  function link(page: HTMLElement, text: string): HTMLAnchorElement {
    const found = Array.from(page.querySelectorAll('a')).find(
      (a) => a.textContent?.replace(/\s+/g, ' ').trim() === text,
    );
    if (!found) throw new Error(`No hay enlace «${text}»`);
    return found;
  }

  afterEach(() => http.verify());

  it('enseña las 10 más recientes y la paginación', async () => {
    const { harness, page } = await open('/noticias');
    expect(page.querySelector('[role=status]')?.textContent).toContain('Cargando noticias');

    const request = expectList({ page: '0', size: '10' });
    expect(request.request.params.has('type')).toBe(false);
    expect(request.request.params.has('status')).toBe(false);
    request.flush(apiPage(TEN, 0, 25));
    harness.detectChanges();

    expect(page.querySelectorAll('cv-news-card')).toHaveLength(10);
    expect(page.querySelector('cv-news-card img')?.getAttribute('loading')).toBeNull();
    expect(link(page, 'Todas').getAttribute('aria-current')).toBe('page');
    const current = page.querySelector('.pagination [aria-current=page]') as HTMLAnchorElement;
    expect(current.textContent).toBe('Página 1');
    expect(link(page, 'Página 3').getAttribute('href')).toBe('/noticias?pagina=3');
    expect(page.querySelector('[aria-label="Página anterior"]')).toBeNull();
    expect(page.querySelector('[aria-label="Página siguiente"]')?.getAttribute('href')).toBe(
      '/noticias?pagina=2',
    );
    expect(response.status).toBeUndefined();
  });

  it('pasa de página conservando el filtro', async () => {
    const { harness, page } = await open('/noticias?tipo=cronicas&pagina=2');
    expectList({ page: '1', type: 'MATCH_REPORT' }).flush(apiPage(TEN, 1, 25));
    harness.detectChanges();

    expect(link(page, 'Crónicas').getAttribute('aria-current')).toBe('page');
    expect(link(page, 'Página 1').getAttribute('href')).toBe('/noticias?tipo=cronicas');
    expect(page.querySelector('[aria-label="Página siguiente"]')?.getAttribute('href')).toBe(
      '/noticias?tipo=cronicas&pagina=3',
    );

    link(page, 'Página 3').click();
    await harness.fixture.whenStable();
    expectList({ page: '2', type: 'MATCH_REPORT' }).flush(apiPage([news(21), news(22)], 2, 25));
    harness.detectChanges();
    expect(page.querySelectorAll('cv-news-card')).toHaveLength(2);
    expect(page.querySelector('[aria-label="Página siguiente"]')).toBeNull();
  });

  it('filtra por tipo volviendo a la primera página', async () => {
    const { harness, page } = await open('/noticias?pagina=2');
    expectList({ page: '1' }).flush(apiPage(TEN, 1, 25));
    harness.detectChanges();

    expect(link(page, 'Eventos').getAttribute('href')).toBe('/noticias?tipo=eventos');
    link(page, 'Comunicados').click();
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/noticias?tipo=comunicados');
    expectList({ page: '0', type: 'STATEMENT' }).flush(apiPage([news(4, 'STATEMENT')], 0, 1));
    harness.detectChanges();

    expect(page.querySelector('.news-card__type')?.textContent).toBe('Comunicado');
    expect(page.querySelector('.pagination')).toBeNull();
  });

  it('avisa si no hay noticias, en general o de ese tipo', async () => {
    const { harness, page } = await open('/noticias');
    expectList({}).flush(apiPage([], 0, 0));
    harness.detectChanges();
    expect(page.textContent).toContain('Todavía no hay noticias publicadas.');

    await harness.navigateByUrl('/noticias?tipo=eventos');
    expectList({ type: 'EVENT' }).flush(apiPage([], 0, 0));
    harness.detectChanges();
    expect(page.textContent).toContain('Todavía no hay noticias de este tipo.');
    expect(link(page, 'Ver todas las noticias').getAttribute('href')).toBe('/noticias');
    expect(response.status).toBeUndefined();
  });

  it('responde 404 a una página que no existe', async () => {
    const { harness, page } = await open('/noticias?pagina=9');
    expectList({ page: '8' }).flush(apiPage([], 8, 25));
    harness.detectChanges();

    expect(page.textContent).toContain('Esta página de noticias no existe.');
    expect(link(page, 'Ir a la primera página').getAttribute('href')).toBe('/noticias');
    expect(page.querySelector('cv-news-card')).toBeNull();
    expect(response.status).toBe(404);
  });

  it('avisa si la API falla y permite reintentar', async () => {
    const { harness, page } = await open('/noticias');
    expectList({}).flush({ status: 500 }, { status: 500, statusText: 'Server Error' });
    harness.detectChanges();

    expect(page.querySelector('[role=alert]')?.textContent).toContain(
      'No se han podido cargar las noticias.',
    );
    expect(response.status).toBe(503);

    (page.querySelector('[role=alert] button') as HTMLButtonElement).click();
    harness.detectChanges();
    expectList({}).flush(apiPage(TEN, 0, 10));
    harness.detectChanges();
    expect(page.querySelectorAll('cv-news-card')).toHaveLength(10);
    expect(page.querySelector('[role=alert]')).toBeNull();
  });
});
